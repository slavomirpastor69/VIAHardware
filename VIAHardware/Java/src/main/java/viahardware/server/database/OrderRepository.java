package viahardware.server.database;

import viahardware.grpc.CreateOrderItem;
import viahardware.grpc.DeliveryType;
import viahardware.grpc.Order;
import viahardware.grpc.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// What the gRPC service needs from storage. The service only knows this
// interface, so the database can be swapped (or faked in tests) without touching it.
public interface OrderRepository {

    // Saves the order and its items and reserves the stock, all or nothing.
    // pickupTime is only used for PICKUP, deliveryAddress only for DELIVERY.
    Order create(int customerId, DeliveryType deliveryType, String deliveryAddress,
                 LocalDateTime pickupTime, List<CreateOrderItem> items);

    List<Order> findAll();

    Optional<Order> findById(int id);

    // Changes the status and updates the product stock to match.
    // employeeId may be null; declineReason is only stored for DECLINED.
    Order updateStatus(int id, OrderStatus from, OrderStatus to, Integer employeeId, String declineReason);
}
