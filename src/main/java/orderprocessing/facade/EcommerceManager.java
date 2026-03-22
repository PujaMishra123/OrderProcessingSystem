package orderprocessing.facade;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import orderprocessing.auth.AuthService;
import orderprocessing.auth.User;
import orderprocessing.catalog.CatalogProduct;
import orderprocessing.catalog.ProductSearchService;
import orderprocessing.checkout.CheckoutSessionRedisStore;
import orderprocessing.checkout.PendingCheckout;
import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderProcessing;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ElectronicsProduct;
import orderprocessing.domain.product.Product;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.domain.product.ProductFactory;
import orderprocessing.exception.CheckoutExpiredException;
import orderprocessing.exception.InsufficientStockException;
import orderprocessing.exception.PaymentFailedException;
import orderprocessing.inventory.InventoryTable;
import orderprocessing.payment.PaymentRequest;
import orderprocessing.payment.PaymentResult;
import orderprocessing.payment.PaymentStrategy;
import orderprocessing.scheduler.PendingOrderScheduler;
import org.springframework.stereotype.Service;

@Service
public class EcommerceManager implements AutoCloseable {

    private final OrderProcessing orders;
    private final ProductFactory productFactory;
    private final InventoryTable inventory;
    private final AuthService authService;
    private final ProductSearchService productSearch;
    private final CheckoutSessionRedisStore checkoutSessionRedis;
    private final List<Product> cart = new ArrayList<>();
    private PendingOrderScheduler scheduler;
    private User currentUser;

    public EcommerceManager(
            OrderProcessing orders,
            ProductFactory productFactory,
            InventoryTable inventory,
            AuthService authService,
            ProductSearchService productSearch,
            CheckoutSessionRedisStore checkoutSessionRedis) {
        this.orders = orders;
        this.productFactory = productFactory;
        this.inventory = inventory;
        this.authService = authService;
        this.productSearch = productSearch;
        this.checkoutSessionRedis = checkoutSessionRedis;
    }

    public User signUp(String email, String password, String displayName) {
        return authService.signUp(email, password, displayName);
    }

    public User login(String email, String password) {
        currentUser = authService.login(email, password);
        return currentUser;
    }

    public void logout() {
        currentUser = null;
    }

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    public String currentCustomerId() {
        return currentUser != null ? currentUser.getId() : "guest";
    }

    public List<CatalogProduct> searchProducts(String query) {
        String actor = currentUser != null ? currentUser.getId() : "anonymous";
        return productSearch.search(query, actor);
    }

    public void displaySearchResults(String query) {
        List<CatalogProduct> hits = searchProducts(query);
        System.out.println("--- Search results for \"" + query + "\" (" + hits.size() + ") ---");
        if (hits.isEmpty()) {
            System.out.println("  (no matches)");
            return;
        }
        hits.forEach(p -> System.out.println("  " + p.sku() + " | " + p.name() + " | " + p.listPrice()));
    }

    public void addToCart(ProductCategory category, String sku, String name, double price, int quantity) {
        cart.add(productFactory.createProduct(category, sku, name, price, quantity));
    }

    public String beginCheckout(String customerId, Duration ttl) {
        if (cart.isEmpty()) {
            throw new IllegalStateException("Cart is empty; add items before beginCheckout()");
        }
        List<Product> snapshot = List.copyOf(cart);
        String checkoutId = UUID.randomUUID().toString();
        inventory.reserveCheckout(checkoutId, customerId, Instant.now().plus(ttl), snapshot);
        cart.clear();
        return checkoutId;
    }

    public Order completeCheckout(String checkoutId, PaymentStrategy payment) {
        PendingCheckout pending = checkoutSessionRedis.requireActive(checkoutId);
        PaymentRequest paymentRequest =
                PaymentRequest.forTimedCheckout(
                        pending.customerId(), totalLines(pending.lines()), checkoutId);

        PaymentResult paymentResult = payment.authorize(paymentRequest);
        if (!paymentResult.success()) {
            inventory.releaseCheckout(checkoutId);
            throw new PaymentFailedException(paymentResult.message());
        }

        if (!checkoutSessionRedis.hasSession(checkoutId)) {
            payment.refund(paymentRequest);
            inventory.releaseCheckout(checkoutId);
            throw new CheckoutExpiredException(
                    "Checkout expired after payment succeeded — inventory released, refund simulated (Redis session)");
        }

        try {
            return orders.placeOrderAfterPaidCheckout(pending.customerId(), pending.lines(), checkoutId);
        } catch (RuntimeException e) {
            payment.refund(paymentRequest);
            inventory.releaseCheckout(checkoutId);
            throw e;
        }
    }

    public void cancelCheckout(String checkoutId) {
        inventory.releaseCheckout(checkoutId);
    }

    public Order buy(String customerId, PaymentStrategy payment, Duration checkoutTtl) {
        String id = beginCheckout(customerId, checkoutTtl);
        return completeCheckout(id, payment);
    }

    public Order buyWithoutCheckoutReservation(String customerId, PaymentStrategy payment) {
        if (cart.isEmpty()) {
            throw new IllegalStateException("Cart is empty; add items before buy()");
        }
        Order placed = orders.createOrder(customerId, List.copyOf(cart), payment);
        cart.clear();
        return placed;
    }

    public void clearCart() {
        cart.clear();
    }

    public List<Product> getCartSnapshot() {
        return List.copyOf(cart);
    }

    public void displayInventory() {
        System.out.println("--- Inventory (on-hand | reserved | available) ---");
        if (inventory.allSkus().isEmpty()) {
            System.out.println("  (no SKUs)");
            return;
        }
        String lines =
                inventory.allSkus().stream()
                        .sorted()
                        .map(
                                sku ->
                                        "  "
                                                + sku
                                                + " → onHand="
                                                + inventory.getOnHand(sku)
                                                + " reserved="
                                                + inventory.getReserved(sku)
                                                + " available="
                                                + inventory.getAvailable(sku))
                        .collect(Collectors.joining("\n"));
        System.out.println(lines);
    }

    public void runConcurrentReservationSample(String sku, int onHandStarting, int parallelBuyers)
            throws InterruptedException {
        inventory.setQuantity(sku, onHandStarting);
        ExecutorService pool = Executors.newFixedThreadPool(parallelBuyers);
        CountDownLatch start = new CountDownLatch(1);
        List<String> log = Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < parallelBuyers; i++) {
            int t = i;
            pool.submit(
                    () -> {
                        try {
                            start.await();
                            String cid = "concurrent-" + sku + "-" + t;
                            List<Product> line = List.of(new ElectronicsProduct(sku, "Concurrent", 1.0, 1));
                            inventory.reserveCheckout(
                                    cid, cid, Instant.now().plus(1, ChronoUnit.HOURS), line);
                            log.add("buyer-" + t + ": reserved 1 of " + sku);
                        } catch (InsufficientStockException e) {
                            log.add("buyer-" + t + ": not in stock — " + e.getMessage());
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            log.add("buyer-" + t + ": interrupted");
                        }
                    });
        }
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);
        log.stream().sorted().forEach(System.out::println);
        for (int i = 0; i < parallelBuyers; i++) {
            inventory.releaseCheckout("concurrent-" + sku + "-" + i);
        }
        System.out.println(
                "[concurrency demo] After releasing demo reservations, " + sku + " onHand=" + inventory.getOnHand(sku));
    }

    public void displayCart() {
        System.out.println("--- Cart (" + cart.size() + " line(s)) ---");
        if (cart.isEmpty()) {
            System.out.println("  (empty)");
            return;
        }
        cart.forEach(p -> System.out.println("  " + p));
    }

    public void displayOrders() {
        System.out.println("--- All orders ---");
        List<Order> all = orders.listAllOrders();
        if (all.isEmpty()) {
            System.out.println("  (none)");
            return;
        }
        all.forEach(o -> System.out.println("  " + o));
    }

    public void displayOrdersByStatus(OrderStatus status) {
        System.out.println("--- Orders with status " + status + " ---");
        orders.listOrdersByStatus(status).forEach(o -> System.out.println("  " + o));
    }

    public void displayOrder(String orderId) {
        System.out.println("--- Order " + orderId + " ---");
        System.out.println("  " + orders.getOrder(orderId));
    }

    public void updateOrderStatus(String orderId, OrderStatus newStatus) {
        orders.updateStatus(orderId, newStatus);
    }

    public void startBackgroundJob() {
        if (scheduler != null) {
            throw new IllegalStateException("Background job already started");
        }
        scheduler = PendingOrderScheduler.forOrderProcessing(orders);
    }

    public int runPromotionCycleOnce() {
        int promoted = orders.promotePendingToProcessing();
        System.out.println("[promotion] Moved " + promoted + " order(s) from PENDING to PROCESSING");
        return promoted;
    }

    public void cancelOrder(String orderId) {
        orders.cancelOrder(orderId);
    }

    public Order getOrder(String orderId) {
        return orders.getOrder(orderId);
    }

    private static double totalLines(List<Product> lines) {
        return lines.stream().mapToDouble(Product::lineTotal).sum();
    }

    @Override
    public void close() {
        if (scheduler != null) {
            scheduler.close();
            scheduler = null;
        }
    }
}
