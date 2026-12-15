package viahardware.server.data;

import viahardware.grpc.CreateOrderItem;
import viahardware.grpc.Order;
import viahardware.grpc.OrderStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// What the gRPC service needs from storage. The service only knows this
// interface, so the database can be swapped (or faked in tests) without touching it.
public interface OrderRepository {

    // Saves a click-and-collect order and its items and reserves the stock, all or nothing.
    Order create(int customerId, LocalDateTime pickupTime, List<CreateOrderItem> items);

    // Every order, newest first
    List<Order> findAll();

    // The orders placed on that day (order_date), newest first
    List<Order> findPlacedOn(LocalDate day);

    // Every order of one customer (order history), newest first
    List<Order> findByCustomer(int customerId);

    Optional<Order> findById(int id);

    // Changes the status and updates the product stock to match.
    // employeeId may be null; declineReason is only stored for DECLINED.
    Order updateStatus(int id, OrderStatus from, OrderStatus to, Integer employeeId, String declineReason);
}
