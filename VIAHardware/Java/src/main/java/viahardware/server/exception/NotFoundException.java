package viahardware.server.exception;

// A customer, product, employee or order id that does not exist.
// The gRPC service turns it into NOT_FOUND (HTTP 404 in the Web API).
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
