package viahardware.server;

import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;
import org.springframework.security.crypto.password.PasswordEncoder;
import viahardware.grpc.CreateCustomerRequest;
import viahardware.grpc.CreateOrderItem;
import viahardware.grpc.CreateOrderRequest;
import viahardware.grpc.GetOrdersRequest;
import viahardware.grpc.Order;
import viahardware.grpc.OrderList;
import viahardware.grpc.OrderServiceGrpc;
import viahardware.grpc.OrderStatus;
import viahardware.grpc.UpdateOrderStatusRequest;
import viahardware.server.database.BusinessRuleException;
import viahardware.server.database.NotFoundException;
import viahardware.server.database.OrderRepository;
import viahardware.server.database.UserRepository;
import viahardware.server.model.User.Address;
import viahardware.server.model.User.Customer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

// Implements OrderService from store.proto.
// Checks the request, then lets the repositories talk to PostgreSQL.
// Errors are not caught here: a method just throws, and GrpcConfig turns the exception
// into the right gRPC status (IllegalArgumentException -> INVALID_ARGUMENT and so on).
@GrpcService
public class OrderServiceImpl extends OrderServiceGrpc.OrderServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);
    private static final DateTimeFormatter PICKUP_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final OrderRepository orders;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    // Spring passes in the repositories and the encoder (dependency injection)
    public OrderServiceImpl(OrderRepository orders, UserRepository users, PasswordEncoder passwordEncoder) {
        this.orders = orders;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void createOrder(CreateOrderRequest request, StreamObserver<Order> responseObserver) {
        if (request.getCustomerId() <= 0) {
            throw invalid("Customer id is required");
        }
        if (request.getItemsCount() == 0) {
            throw invalid("An order needs at least one product");
        }
        for (CreateOrderItem item : request.getItemsList()) {
            if (item.getProductId() <= 0) {
                throw invalid("Product id is required for every item");
            }
            if (item.getQuantity() <= 0) {
                throw invalid("Quantity must be at least 1");
            }
        }

        // Click and collect only: every order needs a pickup time in the future
        LocalDateTime pickupTime = parsePickupTime(request.getPickupTime());
        if (pickupTime.isBefore(LocalDateTime.now())) {
            throw invalid("Pickup time must be in the future");
        }

        Order order = orders.create(request.getCustomerId(), pickupTime, request.getItemsList());
        log.info("Created order {} for {} ({} products, total {})",
                order.getId(), order.getCustomerName(), order.getItemsCount(), order.getTotal());

        responseObserver.onNext(order);
        responseObserver.onCompleted();
    }

    @Override
    public void getOrders(GetOrdersRequest request, StreamObserver<OrderList> responseObserver) {
        responseObserver.onNext(OrderList.newBuilder()
                .addAllOrders(orders.findAll())
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void updateOrderStatus(UpdateOrderStatusRequest request, StreamObserver<Order> responseObserver) {
        Optional<Order> existing = orders.findById(request.getId());
        if (existing.isEmpty()) {
            throw new NotFoundException("Order " + request.getId() + " does not exist");
        }

        OrderStatus from = existing.get().getStatus();
        OrderStatus to = request.getStatus();
        if (!OrderStatusRules.canChange(from, to)) {
            throw new BusinessRuleException("Order " + request.getId() + " cannot go from " + from + " to " + to);
        }
        if (to == OrderStatus.DECLINED && request.getDeclineReason().isBlank()) {
            throw invalid("A reason is required to decline an order");
        }

        Integer employeeId = request.getEmployeeId() > 0 ? request.getEmployeeId() : null;
        Order updated = orders.updateStatus(request.getId(), from, to, employeeId,
                request.getDeclineReason().trim());
        log.info("Order {}: {} -> {}", updated.getId(), from, to);

        responseObserver.onNext(updated);
        responseObserver.onCompleted();
    }

    @Override
    public void createCustomer(CreateCustomerRequest request,
                               StreamObserver<viahardware.grpc.Customer> responseObserver) {
        if (users.customerUsernameExists(request.getUsername())) {
            throw new BusinessRuleException("Username already exists");
        }

        Address address = new Address(
                request.getAddress().getStreet(),
                request.getAddress().getCity(),
                parsePostalCode(request.getAddress().getPostalCode()));

        Customer customer = new Customer(
                request.getFirstName(),
                request.getLastName(),
                request.getUsername(),
                passwordEncoder.encode(request.getPassword()), // only the hash is saved
                address,
                parseDateOfBirth(request.getDateOfBirth()),
                request.getGender());

        Customer created = users.createCustomer(customer);
        log.info("Registered customer {} ({})", created.getCustomerId(), created.getUsername());

        responseObserver.onNext(viahardware.grpc.Customer.newBuilder()
                .setId(created.getCustomerId())
                .setFirstName(created.getFirstName())
                .setLastName(created.getLastName())
                .setUsername(created.getUsername())
                .build());
        responseObserver.onCompleted();
    }

    // Accepts "2026-12-01 14:30" and "2026-12-01T14:30" (what an HTML date-time input sends)
    private static LocalDateTime parsePickupTime(String text) {
        if (text.isBlank()) {
            throw invalid("Pickup time is required");
        }
        try {
            return LocalDateTime.parse(text.trim().replace('T', ' '), PICKUP_TIME);
        } catch (DateTimeParseException e) {
            throw invalid("Pickup time must look like 2026-12-01 14:30");
        }
    }

    private static int parsePostalCode(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw invalid("Postal code must be a number");
        }
    }

    // Blazor sends "yyyy-MM-dd"
    private static LocalDate parseDateOfBirth(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw invalid("Date of birth must look like 2000-01-31");
        }
    }

    private static IllegalArgumentException invalid(String message) {
        return new IllegalArgumentException(message);
    }
}
