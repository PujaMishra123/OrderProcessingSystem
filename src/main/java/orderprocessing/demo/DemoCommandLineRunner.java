package orderprocessing.demo;

import java.time.Duration;
import java.util.NoSuchElementException;
import orderprocessing.domain.order.Order;
import orderprocessing.domain.order.OrderStatus;
import orderprocessing.domain.product.ProductCategory;
import orderprocessing.exception.AuthException;
import orderprocessing.exception.CheckoutExpiredException;
import orderprocessing.exception.PaymentFailedException;
import orderprocessing.facade.EcommerceManager;
import orderprocessing.payment.CardPaymentStrategy;
import orderprocessing.payment.PaymentResult;
import orderprocessing.payment.SlowPaymentStrategy;
import orderprocessing.payment.WalletPaymentStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DemoCommandLineRunner implements CommandLineRunner {

    private static final Duration CHECKOUT_TTL = Duration.ofMinutes(15);

    private final EcommerceManager shop;

    @Value("${demo.run:true}")
    private boolean demoRun;

    public DemoCommandLineRunner(EcommerceManager shop) {
        this.shop = shop;
    }

    @Override
    public void run(String... args) throws Exception {
        if (!demoRun) {
            return;
        }
        try {
            printRequirementChecklist();
            runUserRegistrationLoginAndProductSearch();
            runOrderPlacementAndFulfillmentWalkthrough();
            runCheckoutExpiryAndPaymentFailureScenarios();
            shop.runConcurrentReservationSample("SKU-RACE", 2, 3);
        } finally {
            shop.close();
        }
    }

    private void printRequirementChecklist() {
        System.out.println("Facade demo — requirements covered below:");
        System.out.println("  • Sign up / login (user table) + product search with fake analytics");
        System.out.println("  • Observer pattern: fake email / SMS / push when an order is placed");
        System.out.println("  • Create an order with multiple items (beginCheckout → pay → place)");
        System.out.println("  • Retrieve order details by order ID");
        System.out.println("  • Statuses PENDING, PROCESSING, SHIPPED, DELIVERED + background job");
        System.out.println("  • List all orders and list filtered by status");
        System.out.println("  • Cancel only when PENDING (and rejection when not)");
        System.out.println("  • Inventory: on-hand, reserved, available; updated on successful place; restore on cancel");
        System.out.println("  • Checkout expiry + payment (incl. pay-then-expire → refund + release reservation)");
        System.out.println();
    }

    private void runUserRegistrationLoginAndProductSearch() {
        section("Sign up (user table) — simulates registration screen");
        System.out.println("Registered: " + shop.signUp("alice@shop.demo", "alice123", "Alice").getEmail());
        System.out.println("Registered: " + shop.signUp("bob@shop.demo", "bob456", "Bob").getEmail());
        System.out.println("Registered: " + shop.signUp("carol@shop.demo", "carol789", "Carol").getEmail());
        try {
            shop.signUp("alice@shop.demo", "x", "Duplicate");
        } catch (AuthException e) {
            System.out.println("Expected duplicate email: " + e.getMessage());
        }

        section("Login — simulates login screen (session for checkout customer id + analytics)");
        shop.login("alice@shop.demo", "alice123");
        System.out.println(
                "Logged in: "
                        + shop.getCurrentUser().get().getDisplayName()
                        + " customerId="
                        + shop.currentCustomerId());

        section("Product search — results + fake analytics event per query");
        shop.displaySearchResults("keyboard");
        shop.displaySearchResults("desk");
        shop.logout();
        section("Search while logged out (analytics actor = anonymous)");
        shop.displaySearchResults("cotton");
        shop.login("alice@shop.demo", "alice123");
    }

    private void runOrderPlacementAndFulfillmentWalkthrough() {
        section("Inventory table (seeded before any orders)");
        shop.displayInventory();

        section("Create an order — multiple items (beginCheckout → pay → place) [watch order-placed notifications]");
        shop.addToCart(ProductCategory.ELECTRONICS, "SKU-100", "Wireless mouse", 19.99, 2);
        shop.addToCart(ProductCategory.ELECTRONICS, "SKU-200", "USB cable", 5.50, 1);
        shop.displayCart();
        String cx1 = shop.beginCheckout(shop.currentCustomerId(), CHECKOUT_TTL);
        Order order1 = shop.completeCheckout(cx1, new CardPaymentStrategy());
        System.out.println("Placed (starts PENDING): " + order1);
        shop.displayInventory();

        section("Second order (wallet) — switch user to Bob");
        shop.logout();
        shop.login("bob@shop.demo", "bob456");
        shop.addToCart(ProductCategory.ELECTRONICS, "SKU-300", "Keyboard", 10.00, 3);
        String cx2 = shop.beginCheckout(shop.currentCustomerId(), CHECKOUT_TTL);
        Order order2 = shop.completeCheckout(cx2, new WalletPaymentStrategy());
        System.out.println("Placed: " + order2);

        section("Retrieve order details using the order ID");
        shop.displayOrder(order1.getId());
        System.out.println("Same via getOrder(): " + shop.getOrder(order1.getId()));

        section("Update order status — manual SHIPPED");
        shop.updateOrderStatus(order1.getId(), OrderStatus.SHIPPED);
        shop.displayOrder(order1.getId());

        section("List all orders");
        shop.displayOrders();

        section("List orders — filter by status PENDING");
        shop.displayOrdersByStatus(OrderStatus.PENDING);

        section("Background job — PENDING→PROCESSING every 5 minutes (scheduler + one manual cycle)");
        shop.startBackgroundJob();
        System.out.println(
                "(The scheduler invokes the same promotion logic every 5 minutes; below is one manual cycle.)");
        shop.runPromotionCycleOnce();
        shop.displayOrder(order2.getId());

        section("List orders — filter by status PROCESSING");
        shop.displayOrdersByStatus(OrderStatus.PROCESSING);

        section("Update order status — manual DELIVERED");
        shop.updateOrderStatus(order1.getId(), OrderStatus.DELIVERED);
        shop.displayOrder(order1.getId());

        section("Cancel an order — allowed only while PENDING (restores inventory) — user Carol");
        shop.logout();
        shop.login("carol@shop.demo", "carol789");
        shop.addToCart(ProductCategory.ELECTRONICS, "SKU-400", "Monitor", 99.00, 1);
        String cx3 = shop.beginCheckout(shop.currentCustomerId(), CHECKOUT_TTL);
        Order order3 = shop.completeCheckout(cx3, new CardPaymentStrategy());
        System.out.println("Placed (PENDING): " + order3);
        shop.displayInventory();
        shop.cancelOrder(order3.getId());
        try {
            shop.getOrder(order3.getId());
            System.out.println("Unexpected: cancelled order still found");
        } catch (NoSuchElementException e) {
            System.out.println("After cancel, order is no longer retrievable by ID.");
        }
        shop.displayInventory();

        section("Cancel rejected when status is not PENDING");
        try {
            shop.cancelOrder(order1.getId());
        } catch (IllegalStateException e) {
            System.out.println("Expected: " + e.getMessage());
        }
        try {
            shop.cancelOrder(order2.getId());
        } catch (IllegalStateException e) {
            System.out.println("Expected: " + e.getMessage());
        }

        System.out.println("\n--- Demo complete (all requirements exercised) ---");
    }

    private void runCheckoutExpiryAndPaymentFailureScenarios() throws InterruptedException {
        section("Checkout expired before payment — reservation released, no order");
        shop.addToCart(ProductCategory.ELECTRONICS, "SKU-100", "Late payer", 19.99, 1);
        String late = shop.beginCheckout(shop.currentCustomerId(), Duration.ofMillis(50));
        try {
            Thread.sleep(80);
            shop.completeCheckout(late, new CardPaymentStrategy());
            System.out.println("Unexpected: checkout should have expired");
        } catch (CheckoutExpiredException e) {
            System.out.println("Expected: " + e.getMessage());
        }
        shop.displayInventory();

        section("Payment fails — reservation released, no order");
        shop.addToCart(ProductCategory.ELECTRONICS, "SKU-200", "Bad pay", 5.50, 1);
        String bad = shop.beginCheckout(shop.currentCustomerId(), CHECKOUT_TTL);
        try {
            shop.completeCheckout(bad, request -> PaymentResult.declined("Card declined (fake)"));
            System.out.println("Unexpected: payment should fail");
        } catch (PaymentFailedException e) {
            System.out.println("Expected: " + e.getMessage());
        }
        shop.displayInventory();

        section("Payment succeeds but checkout TTL elapsed during slow gateway — refund + no order");
        shop.addToCart(ProductCategory.ELECTRONICS, "SKU-300", "Slow pay", 10.00, 1);
        String slowId = shop.beginCheckout(shop.currentCustomerId(), Duration.ofMillis(100));
        try {
            shop.completeCheckout(slowId, new SlowPaymentStrategy(250));
            System.out.println("Unexpected: should expire after slow payment");
        } catch (CheckoutExpiredException e) {
            System.out.println("Expected: " + e.getMessage());
        }
        shop.displayInventory();
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("=== " + title + " ===");
    }
}
