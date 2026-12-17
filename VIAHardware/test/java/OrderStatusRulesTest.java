import viahardware.grpc.OrderStatus;
import org.junit.jupiter.api.Test;
import viahardware.server.logic.OrderStatusRules;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class OrderStatusRulesTest {

    @Test
    void allowedNext_returns_correct_statuses_for_pending() {
        assertEquals(
            EnumSet.of(
                OrderStatus.ACCEPTED,
                OrderStatus.DECLINED,
                OrderStatus.CANCELLED
            ),
            OrderStatusRules.allowedNext(OrderStatus.PENDING)
        );
    }

    @Test
    void allowedNext_returns_completed_for_accepted() {
        assertEquals(
            EnumSet.of(OrderStatus.COMPLETED),
            OrderStatusRules.allowedNext(OrderStatus.ACCEPTED)
        );
    }

    @Test
    void final_statuses_have_no_allowed_next_statuses() {
        assertTrue(OrderStatusRules.allowedNext(
            OrderStatus.DECLINED).isEmpty());

        assertTrue(OrderStatusRules.allowedNext(
            OrderStatus.COMPLETED).isEmpty());

        assertTrue(OrderStatusRules.allowedNext(
            OrderStatus.CANCELLED).isEmpty());
    }

    @Test
    void canChange_accepts_valid_transitions() {
        assertTrue(OrderStatusRules.canChange(
            OrderStatus.PENDING, OrderStatus.ACCEPTED));

        assertTrue(OrderStatusRules.canChange(
            OrderStatus.PENDING, OrderStatus.DECLINED));

        assertTrue(OrderStatusRules.canChange(
            OrderStatus.PENDING, OrderStatus.CANCELLED));

        assertTrue(OrderStatusRules.canChange(
            OrderStatus.ACCEPTED, OrderStatus.COMPLETED));
    }

    @Test
    void canEdit_only_while_pending() {
        assertTrue(OrderStatusRules.canEdit(OrderStatus.PENDING));

        assertFalse(OrderStatusRules.canEdit(OrderStatus.ACCEPTED));
        assertFalse(OrderStatusRules.canEdit(OrderStatus.DECLINED));
        assertFalse(OrderStatusRules.canEdit(OrderStatus.COMPLETED));
        assertFalse(OrderStatusRules.canEdit(OrderStatus.CANCELLED));
    }

    @Test
    void canChange_rejects_invalid_transitions() {
        assertFalse(OrderStatusRules.canChange(
            OrderStatus.PENDING, OrderStatus.COMPLETED));

        assertFalse(OrderStatusRules.canChange(
            OrderStatus.ACCEPTED, OrderStatus.DECLINED));

        assertFalse(OrderStatusRules.canChange(
            OrderStatus.DECLINED, OrderStatus.PENDING));
    }
}
