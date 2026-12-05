package viahardware.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;
import org.springframework.security.crypto.password.PasswordEncoder;
import viahardware.grpc.AuthServiceGrpc;
import viahardware.grpc.LoginReply;
import viahardware.grpc.LoginRequest;
import viahardware.grpc.Role;
import viahardware.server.database.UserRepository;
import viahardware.server.model.User.UserAccount;

import java.util.Optional;

// Implements AuthService from store.proto: checks a username and password
// against the customer table first, then the employee table.
// Spring creates this class once, passes in the repository and the encoder, and adds it to the gRPC server.
@GrpcService
public class AuthServiceImpl extends AuthServiceGrpc.AuthServiceImplBase {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void login(LoginRequest request, StreamObserver<LoginReply> responseObserver) {
        String username = request.getUsername().trim();
        String password = request.getPassword();

        if (username.isEmpty() || password.isEmpty()) {
            throw new IllegalArgumentException("Enter your username and password");
        }

        // matches() is false for a wrong password and for a password saved as plain text
        // (before hashing was added), so no try/catch is needed
        Optional<UserAccount> customer = users.findCustomer(username);
        if (customer.isPresent() && passwordEncoder.matches(password, customer.get().passwordHash())) {
            reply(responseObserver, customer.get(), Role.CUSTOMER);
            return;
        }

        Optional<UserAccount> employee = users.findEmployee(username);
        if (employee.isPresent() && passwordEncoder.matches(password, employee.get().passwordHash())) {
            reply(responseObserver, employee.get(), Role.EMPLOYEE);
            return;
        }

        // Same message for a wrong username and a wrong password,
        // so nobody can find out which usernames exist
        throw Status.UNAUTHENTICATED
                .withDescription("Wrong username or password")
                .asRuntimeException();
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
}
