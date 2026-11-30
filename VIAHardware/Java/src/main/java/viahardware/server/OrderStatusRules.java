package viahardware.server;

import viahardware.grpc.OrderStatus;

import java.util.EnumSet;
import java.util.Set;

// Which status changes are allowed (the statuses come from the CHECK in schema.sql).
//
// PENDING  -> ACCEPTED, DECLINED, CANCELLED
// ACCEPTED -> COMPLETED, CANCELLED
// DECLINED, COMPLETED, CANCELLED are final.
public final class OrderStatusRules {

    private OrderStatusRules() {
    }

    public static Set<OrderStatus> allowedNext(OrderStatus current) {
        return switch (current) {
            case PENDING -> EnumSet.of(OrderStatus.ACCEPTED, OrderStatus.DECLINED, OrderStatus.CANCELLED);
            case ACCEPTED -> EnumSet.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED);
            default -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public static boolean canChange(OrderStatus from, OrderStatus to) {
        return allowedNext(from).contains(to);
    }
}
