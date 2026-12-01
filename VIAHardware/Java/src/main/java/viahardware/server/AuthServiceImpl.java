package viahardware.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.mindrot.jbcrypt.BCrypt;
import viahardware.grpc.AuthServiceGrpc;
import viahardware.grpc.LoginReply;
import viahardware.grpc.LoginRequest;
import viahardware.grpc.Role;
import viahardware.server.model.DAO.UserDAO;
import viahardware.server.model.User.UserAccount;

import java.sql.SQLException;
import java.util.Optional;

// Implements AuthService from store.proto: checks a username and password
// against the customer table first, then the employee table.
public class AuthServiceImpl extends AuthServiceGrpc.AuthServiceImplBase {

    private final UserDAO userDAO = UserDAO.getInstance();

    @Override
    public void login(LoginRequest request, StreamObserver<LoginReply> responseObserver) {
        String username = request.getUsername().trim();
        String password = request.getPassword();

        if (username.isEmpty() || password.isEmpty()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Enter your username and password")
                    .asRuntimeException());
            return;
        }

        try {
            Optional<UserAccount> customer = userDAO.findCustomer(username);
            if (customer.isPresent() && passwordMatches(password, customer.get().passwordHash())) {
                reply(responseObserver, customer.get(), Role.CUSTOMER);
                return;
            }

            Optional<UserAccount> employee = userDAO.findEmployee(username);
            if (employee.isPresent() && passwordMatches(password, employee.get().passwordHash())) {
                reply(responseObserver, employee.get(), Role.EMPLOYEE);
                return;
            }

            // Same message for a wrong username and a wrong password,
            // so nobody can find out which usernames exist
            responseObserver.onError(Status.UNAUTHENTICATED
                    .withDescription("Wrong username or password")
                    .asRuntimeException());

        } catch (SQLException e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Database error during login")
                    .asRuntimeException());
        }
    }

    private static void reply(StreamObserver<LoginReply> responseObserver, UserAccount user, Role role) {
        responseObserver.onNext(LoginReply.newBuilder()
                .setUserId(user.id())
                .setUsername(user.username())
                .setFirstName(user.firstName())
                .setLastName(user.lastName())
                .setRole(role)
                .build());
        responseObserver.onCompleted();
    }

    // A password saved as plain text (before hashing was added) is not a valid
    // BCrypt hash, and BCrypt throws for it. Treat that as a wrong password.
    private static boolean passwordMatches(String password, String hash) {
        try {
            return BCrypt.checkpw(password, hash);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
