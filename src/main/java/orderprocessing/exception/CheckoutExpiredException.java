package orderprocessing.exception;

public final class CheckoutExpiredException extends RuntimeException {

    public CheckoutExpiredException(String message) {
        super(message);
    }
}
