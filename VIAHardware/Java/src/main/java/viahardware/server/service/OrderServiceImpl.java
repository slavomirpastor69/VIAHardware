package viahardware.server.service;

import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.grpc.server.service.GrpcService;
import org.springframework.security.crypto.password.PasswordEncoder;
import viahardware.grpc.CreateCustomerRequest;
import viahardware.grpc.CreateOrderItem;
import viahardware.grpc.CreateOrderRequest;
import viahardware.grpc.DeleteCustomerReply;
import viahardware.grpc.DeleteCustomerRequest;
import viahardware.grpc.GetCustomerRequest;
import viahardware.grpc.GetOrdersRequest;
import viahardware.grpc.Order;
import viahardware.grpc.OrderList;
import viahardware.grpc.OrderServiceGrpc;
import viahardware.grpc.OrderStatus;
import viahardware.grpc.UpdateCustomerRequest;
import viahardware.grpc.UpdateOrderRequest;
import viahardware.grpc.UpdateOrderStatusRequest;
import viahardware.server.exception.BusinessRuleException;
import viahardware.server.exception.NotFoundException;
import viahardware.server.data.OrderRepository;
import viahardware.server.data.UserRepository;
import viahardware.server.logic.OrderStatusRules;
import viahardware.server.model.Address;
import viahardware.server.model.Customer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

// Implements OrderService from store.proto.
// Checks the request, then lets the repositories talk to PostgreSQL.
// Errors are not caught here: a method just throws, and GrpcConfig turns the exception
// into the right gRPC status (IllegalArgumentException -> INVALID_ARGUMENT and so on).
@GrpcService
public class OrderServiceImpl extends OrderServiceGrpc.OrderServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);
    // The shop's time zone; pickup times are stored as local shop time
    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Warsaw");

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
        checkItems(request.getItemsList());
        LocalDateTime pickupTime = parseFuturePickupTime(request.getPickupTime());

        Order order = orders.create(request.getCustomerId(), pickupTime, request.getItemsList());
        log.info("Created order {} for {} ({} products, total {})",
                order.getId(), order.getCustomerName(), order.getItemsCount(), order.getTotal());

        responseObserver.onNext(order);
        responseObserver.onCompleted();
    }

    @Override
    public void getOrders(GetOrdersRequest request, StreamObserver<OrderList> responseObserver) {
        // "Today" = orders to be picked up today, in the shop's time zone (Europe/Warsaw)
        List<Order> found = request.getCustomerId() > 0
            ? orders.findByCustomer(request.getCustomerId())   // customer: own order history
            : request.getTodayOnly()
                ? orders.findPickupOn(LocalDate.now(SHOP_ZONE))
                : orders.findAll();

        responseObserver.onNext(OrderList.newBuilder()
                .addAllOrders(found)
                .build());
        responseObserver.onCompleted();
    }

    // The customer changes the pickup time and/or the products of their own order
    @Override
    public void updateOrder(UpdateOrderRequest request, StreamObserver<Order> responseObserver) {
        Order existing = orders.findById(request.getId())
                .orElseThrow(() -> new NotFoundException("Order " + request.getId() + " does not exist"));

        if (request.getCustomerId() != existing.getCustomerId()) {
            throw new BusinessRuleException("You can only edit your own orders");
        }
        if (!OrderStatusRules.canEdit(existing.getStatus())) {
            throw new BusinessRuleException("Order " + request.getId() + " is " + existing.getStatus()
                    + " and can no longer be edited");
        }

        checkItems(request.getItemsList());
        LocalDateTime pickupTime = parseFuturePickupTime(request.getPickupTime());

        Order updated = orders.update(request.getId(), pickupTime, request.getItemsList());
        log.info("Order {} edited by {} ({} products, total {}, pickup {})", updated.getId(),
                updated.getCustomerName(), updated.getItemsCount(), updated.getTotal(), updated.getPickupTime());

        responseObserver.onNext(updated);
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

        if (to == OrderStatus.CANCELLED && request.getCustomerId() != existing.get().getCustomerId()) {
            throw new BusinessRuleException("You can only cancel your own orders");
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

    @Override
    public void getCustomer(GetCustomerRequest request,
                            StreamObserver<viahardware.grpc.Customer> responseObserver) {
        Customer customer = users.findCustomerById(request.getId())
                .orElseThrow(() -> new NotFoundException("Customer " + request.getId() + " does not exist"));

        responseObserver.onNext(toGrpc(customer));
        responseObserver.onCompleted();
    }

    // Changes everything except the username. An empty password keeps the current one.
    @Override
    public void updateCustomer(UpdateCustomerRequest request,
                               StreamObserver<viahardware.grpc.Customer> responseObserver) {
        Customer existing = users.findCustomerById(request.getId())
                .orElseThrow(() -> new NotFoundException("Customer " + request.getId() + " does not exist"));

        if (request.getFirstName().isBlank() || request.getLastName().isBlank()) {
            throw invalid("First and last name are required");
        }

        Address address = new Address(
                request.getAddress().getStreet().trim(),
                request.getAddress().getCity().trim(),
                parsePostalCode(request.getAddress().getPostalCode()));

        String newPassword = request.getPassword().isEmpty()
                ? null                                           // null = keep the saved hash
                : passwordEncoder.encode(request.getPassword());

        Customer changed = new Customer(
                request.getFirstName().trim(),
                request.getLastName().trim(),
                existing.getUsername(),                          // the username never changes
                newPassword,
                address,
                parseDateOfBirth(request.getDateOfBirth()),
                request.getGender(),
                existing.getCustomerId());

        Customer updated = users.updateCustomer(changed);
        log.info("Updated customer {} ({})", updated.getCustomerId(), updated.getUsername());

        responseObserver.onNext(toGrpc(updated));
        responseObserver.onCompleted();
    }

    @Override
    public void deleteCustomer(DeleteCustomerRequest request,
                               StreamObserver<DeleteCustomerReply> responseObserver) {
        users.deleteCustomer(request.getId());
        log.info("Deleted customer {}", request.getId());

        responseObserver.onNext(DeleteCustomerReply.getDefaultInstance());
        responseObserver.onCompleted();
    }

    // Model Customer -> the gRPC message (never sends the password)
    private static viahardware.grpc.Customer toGrpc(Customer customer) {
        return viahardware.grpc.Customer.newBuilder()
                .setId(customer.getCustomerId())
                .setFirstName(customer.getFirstName())
                .setLastName(customer.getLastName())
                .setUsername(customer.getUsername())
                .setAddress(viahardware.grpc.Address.newBuilder()
                        .setStreet(nullToEmpty(customer.getAddress().getStreet()))
                        .setCity(nullToEmpty(customer.getAddress().getCity()))
                        .setPostalCode(customer.getAddress().getPostalCode() == 0
                                ? "" : String.valueOf(customer.getAddress().getPostalCode())))
                .setDateOfBirth(customer.getDateOfBirth() == null ? "" : customer.getDateOfBirth().toString())
                .setGender(nullToEmpty(customer.getGender()))
                .build();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static void checkItems(List<CreateOrderItem> items) {
        if (items.isEmpty()) {
            throw invalid("An order needs at least one product");
        }
        for (CreateOrderItem item : items) {
            if (item.getProductId() <= 0) {
                throw invalid("Product id is required for every item");
            }
            if (item.getQuantity() <= 0) {
                throw invalid("Quantity must be at least 1");
            }
        }
    }

    // Click and collect only: every order needs a pickup time in the future
    private static LocalDateTime parseFuturePickupTime(String text) {
        LocalDateTime pickupTime = parsePickupTime(text);
        if (pickupTime.isBefore(LocalDateTime.now())) {
            throw invalid("Pickup time must be in the future");
        }
        return pickupTime;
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
