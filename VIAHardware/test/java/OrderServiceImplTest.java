import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import viahardware.grpc.*;
import viahardware.server.data.OrderRepository;
import viahardware.server.data.UserRepository;
import viahardware.server.exception.BusinessRuleException;
import viahardware.server.exception.NotFoundException;
import viahardware.server.service.OrderServiceImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Editing and cancelling an order as a customer
class OrderServiceImplTest {

    private static final int ORDER = 5;
    private static final int OWNER = 1;
    private static final int SOMEONE_ELSE = 2;
    private static final CreateOrderItem ITEM =
        CreateOrderItem.newBuilder().setProductId(10).setQuantity(3).build();

    private OrderRepository orders;
    private OrderServiceImpl service;
    private StreamObserver<Order> observer;

    @BeforeEach
    void setUp() {
        orders = mock(OrderRepository.class);
        service = new OrderServiceImpl(orders, mock(UserRepository.class), mock(PasswordEncoder.class));
        observer = mock(StreamObserver.class);
    }

    private void savedOrder(OrderStatus status) {
        when(orders.findById(ORDER)).thenReturn(Optional.of(
            Order.newBuilder().setId(ORDER).setCustomerId(OWNER).setStatus(status).build()));
    }

    private static UpdateOrderRequest.Builder edit() {
        return UpdateOrderRequest.newBuilder()
            .setId(ORDER)
            .setCustomerId(OWNER)
            .setPickupTime("2099-12-01T14:30")
            .addItems(ITEM);
    }

    private void assertEditFails(Class<? extends Exception> expected, UpdateOrderRequest.Builder request) {
        assertThrows(expected, () -> service.updateOrder(request.build(), observer));
        verify(orders, never()).update(anyInt(), any(), any());
        verifyNoInteractions(observer);
    }

    @Test
    void updateOrder_saves_pickup_time_and_items_of_pending_order() {
        savedOrder(OrderStatus.PENDING);
        Order updated = Order.newBuilder().setId(ORDER).setPickupTime("2099-12-01 14:30").build();
        when(orders.update(ORDER, LocalDateTime.of(2099, 12, 1, 14, 30), List.of(ITEM))).thenReturn(updated);

        service.updateOrder(edit().build(), observer);

        verify(observer).onNext(updated);
        verify(observer).onCompleted();
    }

    @Test
    void updateOrder_rejects_order_that_is_not_pending() {
        for (OrderStatus status : List.of(OrderStatus.ACCEPTED, OrderStatus.DECLINED,
                OrderStatus.COMPLETED, OrderStatus.CANCELLED)) {
            savedOrder(status);
            assertEditFails(BusinessRuleException.class, edit());
        }
    }

    @Test
    void updateOrder_rejects_order_of_someone_else() {
        savedOrder(OrderStatus.PENDING);
        assertEditFails(BusinessRuleException.class, edit().setCustomerId(SOMEONE_ELSE));
    }

    @Test
    void updateOrder_rejects_unknown_order() {
        when(orders.findById(ORDER)).thenReturn(Optional.empty());
        assertEditFails(NotFoundException.class, edit());
    }

    @Test
    void updateOrder_rejects_invalid_pickup_time() {
        savedOrder(OrderStatus.PENDING);
        assertEditFails(IllegalArgumentException.class, edit().setPickupTime(""));
        assertEditFails(IllegalArgumentException.class, edit().setPickupTime("tomorrow"));
        assertEditFails(IllegalArgumentException.class, edit().setPickupTime("2020-01-01 12:00"));
    }

    @Test
    void updateOrder_rejects_invalid_items() {
        savedOrder(OrderStatus.PENDING);
        assertEditFails(IllegalArgumentException.class, edit().clearItems());
        assertEditFails(IllegalArgumentException.class,
            edit().addItems(CreateOrderItem.newBuilder().setProductId(11).setQuantity(0)));
    }

    private UpdateOrderStatusRequest cancelAs(int customerId) {
        return UpdateOrderStatusRequest.newBuilder()
            .setId(ORDER).setStatus(OrderStatus.CANCELLED).setCustomerId(customerId).build();
    }

    @Test
    void customer_can_cancel_own_pending_order() {
        savedOrder(OrderStatus.PENDING);
        Order cancelled = Order.newBuilder().setId(ORDER).setStatus(OrderStatus.CANCELLED).build();
        when(orders.updateStatus(ORDER, OrderStatus.PENDING, OrderStatus.CANCELLED, null, ""))
            .thenReturn(cancelled);

        service.updateOrderStatus(cancelAs(OWNER), observer);

        verify(observer).onNext(cancelled);
        verify(observer).onCompleted();
    }

    @Test
    void customer_cannot_cancel_accepted_order_or_order_of_someone_else() {
        savedOrder(OrderStatus.ACCEPTED);
        assertThrows(BusinessRuleException.class, () -> service.updateOrderStatus(cancelAs(OWNER), observer));

        savedOrder(OrderStatus.PENDING);
        assertThrows(BusinessRuleException.class, () -> service.updateOrderStatus(cancelAs(SOMEONE_ELSE), observer));

        verify(orders, never()).updateStatus(anyInt(), any(), any(), any(), any());
    }
}
