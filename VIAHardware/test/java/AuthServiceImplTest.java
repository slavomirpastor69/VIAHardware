import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import viahardware.grpc.*;
import viahardware.server.data.UserRepository;
import viahardware.server.model.UserAccount;
import viahardware.server.service.AuthServiceImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {

    private UserRepository users;
    private PasswordEncoder passwordEncoder;
    private AuthServiceImpl service;
    private StreamObserver<LoginReply> responseObserver;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);

        service = new AuthServiceImpl(users, passwordEncoder);
        responseObserver = mock(StreamObserver.class);
    }

    @Test
    void login_succeeds_for_customer() {
        UserAccount customer = new UserAccount(
            1, "john", "John", "Smith", "hashedPassword"
        );

        when(users.findCustomer("john")).thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("password123", "hashedPassword"))
            .thenReturn(true);

        service.login(
            LoginRequest.newBuilder()
                .setUsername("john")
                .setPassword("password123")
                .build(),
            responseObserver
        );

        verify(responseObserver).onNext(argThat(reply ->
            reply.getUserId() == 1
                && reply.getUsername().equals("john")
                && reply.getFirstName().equals("John")
                && reply.getLastName().equals("Smith")
                && reply.getRole() == Role.CUSTOMER
        ));

        verify(responseObserver).onCompleted();
    }

    @Test
    void login_succeeds_for_employee() {
        UserAccount employee = new UserAccount(
            2, "employee", "Jane", "Doe", "employeeHash"
        );

        when(users.findCustomer("employee")).thenReturn(Optional.empty());
        when(users.findEmployee("employee")).thenReturn(Optional.of(employee));
        when(passwordEncoder.matches("secret", "employeeHash"))
            .thenReturn(true);

        service.login(
            LoginRequest.newBuilder()
                .setUsername("employee")
                .setPassword("secret")
                .build(),
            responseObserver
        );

        verify(responseObserver).onNext(argThat(reply ->
            reply.getUserId() == 2
                && reply.getRole() == Role.EMPLOYEE
        ));

        verify(responseObserver).onCompleted();
    }

    @Test
    void login_rejects_wrong_password() {
        UserAccount customer = new UserAccount(
            1, "john", "John", "Smith", "hashedPassword"
        );

        when(users.findCustomer("john")).thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("wrong", "hashedPassword"))
            .thenReturn(false);
        when(users.findEmployee("john")).thenReturn(Optional.empty());

        StatusRuntimeException exception = assertThrows(
            StatusRuntimeException.class,
            () -> service.login(
                LoginRequest.newBuilder()
                    .setUsername("john")
                    .setPassword("wrong")
                    .build(),
                responseObserver
            )
        );

        assertEquals(Status.Code.UNAUTHENTICATED,
            Status.fromThrowable(exception).getCode());

        verify(responseObserver, never()).onNext(any());
    }

    @Test
    void login_rejects_unknown_username() {
        when(users.findCustomer("unknown")).thenReturn(Optional.empty());
        when(users.findEmployee("unknown")).thenReturn(Optional.empty());

        StatusRuntimeException exception = assertThrows(
            StatusRuntimeException.class,
            () -> service.login(
                LoginRequest.newBuilder()
                    .setUsername("unknown")
                    .setPassword("password")
                    .build(),
                responseObserver
            )
        );

        assertEquals(Status.Code.UNAUTHENTICATED,
            Status.fromThrowable(exception).getCode());
    }

    @Test
    void login_rejects_empty_username() {
        assertThrows(
            IllegalArgumentException.class,
            () -> service.login(
                LoginRequest.newBuilder()
                    .setUsername("   ")
                    .setPassword("password")
                    .build(),
                responseObserver
            )
        );

        verify(users, never()).findCustomer(anyString());
        verify(users, never()).findEmployee(anyString());
    }

    @Test
    void login_rejects_empty_password() {
        assertThrows(
            IllegalArgumentException.class,
            () -> service.login(
                LoginRequest.newBuilder()
                    .setUsername("john")
                    .setPassword("")
                    .build(),
                responseObserver
            )
        );

        verify(users, never()).findCustomer(anyString());
        verify(users, never()).findEmployee(anyString());
    }

    @Test
    void login_trims_username_before_searching() {
        UserAccount customer = new UserAccount(
            1, "john", "John", "Smith", "hashedPassword"
        );

        when(users.findCustomer("john")).thenReturn(Optional.of(customer));
        when(passwordEncoder.matches("password", "hashedPassword"))
            .thenReturn(true);

        service.login(
            LoginRequest.newBuilder()
                .setUsername("  john  ")
                .setPassword("password")
                .build(),
            responseObserver
        );

        verify(users).findCustomer("john");
        verify(responseObserver).onCompleted();
    }
}
