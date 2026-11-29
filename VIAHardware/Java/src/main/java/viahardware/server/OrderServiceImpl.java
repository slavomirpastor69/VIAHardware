package viahardware.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import viahardware.grpc.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// Implements the service defined in store.proto.
// Orders live in memory for the PoC; later this class talks to PostgreSQL.
public class OrderServiceImpl extends OrderServiceGrpc.OrderServiceImplBase {

    private final Map<Integer, Order> orders = new ConcurrentHashMap<>();
    private final AtomicInteger nextId = new AtomicInteger(1);

    @Override
    public void createOrder(CreateOrderRequest request, StreamObserver<Order> responseObserver) {
        if (request.getCustomerName().isBlank() || request.getProductName().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Customer name and product are required")
                    .asRuntimeException());
            return;
        }
        if (request.getQuantity() <= 0) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Quantity must be at least 1")
                    .asRuntimeException());
            return;
        }

        Order order = Order.newBuilder()
                .setId(nextId.getAndIncrement())
                .setCustomerName(request.getCustomerName())
                .setProductName(request.getProductName())
                .setQuantity(request.getQuantity())
                .setStatus(OrderStatus.PENDING)
                .setCreatedAt(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .build();

        orders.put(order.getId(), order);
        System.out.println("Created order " + order.getId() + " for " + order.getCustomerName());

        responseObserver.onNext(order);
        responseObserver.onCompleted();
    }

    @Override
    public void getOrders(GetOrdersRequest request, StreamObserver<OrderList> responseObserver) {
        OrderList.Builder list = OrderList.newBuilder();
        orders.values().stream()
                .sorted(Comparator.comparing(Order::getId))
                .forEach(list::addOrders);

        responseObserver.onNext(list.build());
        responseObserver.onCompleted();
    }

    @Override
    public void updateOrderStatus(UpdateOrderStatusRequest request, StreamObserver<Order> responseObserver) {
        Order existing = orders.get(request.getId());
        if (existing == null) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Order " + request.getId() + " does not exist")
                    .asRuntimeException());
            return;
        }

        // protobuf objects are immutable: copy with the new status
        Order updated = existing.toBuilder().setStatus(request.getStatus()).build();
        orders.put(updated.getId(), updated);
        System.out.println("Order " + updated.getId() + " -> " + updated.getStatus());

        responseObserver.onNext(updated);
        responseObserver.onCompleted();
    }
}
