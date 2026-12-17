package viahardware.server.logic;

import viahardware.grpc.OrderStatus;

import java.util.EnumSet;
import java.util.Set;

// Which status changes are allowed (the statuses come from the CHECK in schema.sql).
//
// PENDING  -> ACCEPTED or DECLINED (employee), or CANCELLED (customer cancels before it is accepted)
// ACCEPTED -> COMPLETED (customer picked it up)
// DECLINED, COMPLETED and CANCELLED are final.
public final class OrderStatusRules {

    private OrderStatusRules() {
    }

    public static Set<OrderStatus> allowedNext(OrderStatus current) {
        return switch (current) {
            case PENDING -> EnumSet.of(OrderStatus.ACCEPTED, OrderStatus.DECLINED, OrderStatus.CANCELLED);
            case ACCEPTED -> EnumSet.of(OrderStatus.COMPLETED);
            default -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    // The customer can change the pickup time and the products until the shop has answered
    public static boolean canEdit(OrderStatus current) {
        return current == OrderStatus.PENDING;
    }

    public static boolean canChange(OrderStatus from, OrderStatus to) {
        return allowedNext(from).contains(to);
    }
}
