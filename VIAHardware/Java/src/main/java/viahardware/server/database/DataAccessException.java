package viahardware.server.database;

// Something went wrong talking to the database (connection lost, SQL error...).
// Unchecked wrapper around SQLException, so the gRPC service can catch one type
// and send a clean INTERNAL error to the C# server.
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
