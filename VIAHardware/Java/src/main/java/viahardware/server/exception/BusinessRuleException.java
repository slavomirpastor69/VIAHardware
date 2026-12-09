package viahardware.server.exception;

// The request is valid, but the current data does not allow it,
// e.g. not enough stock. The gRPC service turns it into FAILED_PRECONDITION
// (HTTP 409 Conflict in the Web API).
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
