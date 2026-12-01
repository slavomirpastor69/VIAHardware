package viahardware.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import viahardware.grpc.*;
import viahardware.server.database.BusinessRuleException;
import viahardware.server.database.DataAccessException;
import viahardware.server.database.NotFoundException;
import viahardware.server.database.OrderRepository;
import viahardware.server.database.ProductRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import viahardware.grpc.CreateCustomerRequest;
import viahardware.server.model.DAO.CustomerDAO;
import viahardware.server.model.User.Address;
import java.time.LocalDate;
import org.mindrot.jbcrypt.BCrypt;

// Implements the service defined in store.proto.
// Checks the request, then lets the OrderRepository talk to PostgreSQL.
public class OrderServiceImpl extends OrderServiceGrpc.OrderServiceImplBase {

    private static final DateTimeFormatter PICKUP_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final OrderRepository repository;
    private final ProductRepository productRepository;
    private final CustomerDAO customerDAO = CustomerDAO.getInstance();

    public OrderServiceImpl(OrderRepository repository, ProductRepository productRepository) {
        this.repository = repository;
        this.productRepository = productRepository;
    }

    @Override
    public void createOrder(CreateOrderRequest request, StreamObserver<Order> responseObserver) {
        try {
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

            Order order = repository.create(request.getCustomerId(), pickupTime, request.getItemsList());
            System.out.println("Created order " + order.getId() + " for " + order.getCustomerName()
                    + " (" + order.getItemsCount() + " products, total " + order.getTotal() + ")");

            responseObserver.onNext(order);
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            sendError(responseObserver, e);
        }
    }

    @Override
    public void getOrders(GetOrdersRequest request, StreamObserver<OrderList> responseObserver) {
        try {
            OrderList list = OrderList.newBuilder()
                    .addAllOrders(repository.findAll())
                    .build();

            responseObserver.onNext(list);
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            sendError(responseObserver, e);
        }
    }

    @Override
    public void updateOrderStatus(UpdateOrderStatusRequest request, StreamObserver<Order> responseObserver) {
        try {
            Optional<Order> existing = repository.findById(request.getId());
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
            Order updated = repository.updateStatus(request.getId(), from, to, employeeId,
                    request.getDeclineReason().trim());
            System.out.println("Order " + updated.getId() + ": " + from + " -> " + to);

            responseObserver.onNext(updated);
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            sendError(responseObserver, e);
        }
    }

    @Override
    public void getProducts(GetProductsRequest request, StreamObserver<ProductList> responseObserver) {
        try {
            ProductList list = ProductList.newBuilder()
                    .addAllProducts(productRepository.findAll(request.getCategoryId()))
                    .build();

            responseObserver.onNext(list);
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            sendError(responseObserver, e);
        }
    }

    @Override
    public void getProduct(GetProductRequest request, StreamObserver<Product> responseObserver) {
        try {
            Product product = productRepository.findById(request.getId())
                    .orElseThrow(() -> new NotFoundException("Product " + request.getId() + " does not exist"));

            responseObserver.onNext(product);
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            sendError(responseObserver, e);
        }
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

    private static IllegalArgumentException invalid(String message) {
        return new IllegalArgumentException(message);
    }

    // Turns our exceptions into gRPC status codes, which the Web API turns into HTTP codes
    private static void sendError(StreamObserver<?> responseObserver, RuntimeException e) {
        Status status;
        if (e instanceof IllegalArgumentException) {
            status = Status.INVALID_ARGUMENT;         // 400
        } else if (e instanceof NotFoundException) {
            status = Status.NOT_FOUND;                // 404
        } else if (e instanceof BusinessRuleException) {
            status = Status.FAILED_PRECONDITION;      // 409
        } else if (e instanceof DataAccessException) {
            // the real SQL error is printed here; C# only gets the short message
            System.err.println(e.getMessage() + ": " + (e.getCause() != null ? e.getCause().getMessage() : ""));
            status = Status.INTERNAL;                 // 500
        } else {
            e.printStackTrace();
            status = Status.INTERNAL;
        }
        responseObserver.onError(status.withDescription(e.getMessage()).asRuntimeException());
    }

    @Override
    public void createCustomer(CreateCustomerRequest request, StreamObserver<viahardware.grpc.Customer> responseObserver) {
        try {
            Address address = new Address(
                request.getAddress().getStreet(),
                request.getAddress().getCity(),
                Integer.parseInt(request.getAddress().getPostalCode())
            );

            LocalDate dateOfBirth = LocalDate.parse(request.getDateOfBirth());

            viahardware.server.model.User.Customer customer =
                new viahardware.server.model.User.Customer(
                    request.getFirstName(),
                    request.getLastName(),
                    request.getUsername(),
                    BCrypt.hashpw(request.getPassword(), BCrypt.gensalt()), // only the hash is saved
                    address,
                    dateOfBirth,
                    request.getGender()
                );

            if (customerDAO.usernameExists(request.getUsername())) {
                throw new RuntimeException("Username already exists");
            }

            viahardware.server.model.User.Customer createdCustomer =
                customerDAO.createCustomer(customer);

            viahardware.grpc.Customer grpcCustomer = viahardware.grpc.Customer.newBuilder()
                .setId(createdCustomer.getCustomerId())
                .setFirstName(createdCustomer.getFirstName())
                .setLastName(createdCustomer.getLastName())
                .setUsername(createdCustomer.getUsername())
                .build();

            responseObserver.onNext(grpcCustomer);
            responseObserver.onCompleted();

        } catch (Exception e) {
            responseObserver.onError(
                Status.INTERNAL
                    .withDescription("Could not register customer: " + e.getMessage())
                    .asRuntimeException()
            );
        }
    }
}
