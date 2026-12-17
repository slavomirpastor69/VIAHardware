package viahardware.server.data;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import viahardware.grpc.CreateOrderItem;
import viahardware.grpc.Order;
import viahardware.grpc.OrderItem;
import viahardware.grpc.OrderStatus;
import viahardware.server.exception.BusinessRuleException;
import viahardware.server.exception.NotFoundException;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

// Stores orders in the PostgreSQL tables from schema.sql:
//   orders      one row per order (always click and collect)
//   order_item  one row per product in an order (with the price at order time)
//   product     stock / reserved are updated when orders change status
//   customer    used for the customer name
//
// Stock rules:
//   new order              -> reserved += quantity  (fails if stock - reserved is too low)
//   edited while pending   -> reserved += new quantity - old quantity
//   declined or cancelled  -> reserved -= quantity  (items go back on the shelf)
//   completed              -> stock -= quantity, reserved -= quantity (items left the shop)
//
// Anything that changes more than one row is @Transactional: Spring starts a transaction,
// commits it at the end and rolls everything back if any exception is thrown, so it either
// fully happens or not at all. JdbcTemplate uses PreparedStatement with ? placeholders
// everywhere, which prevents SQL injection.
@Repository
public class PostgresOrderRepository implements OrderRepository {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter PICKUP_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String SELECT_ORDERS =
            "SELECT o.order_id, o.customer_id, c.first_name, c.last_name, o.handled_by, o.order_date, "
                    + "o.status, o.pickup_time, o.decline_reason "
                    + "FROM orders o JOIN customer c ON c.customer_id = o.customer_id ";

    private static final String SELECT_ITEMS =
            "SELECT oi.order_id, oi.product_id, p.name, oi.quantity, oi.unit_price "
                    + "FROM order_item oi JOIN product p ON p.product_id = oi.product_id ";

    private final JdbcTemplate jdbc;

    public PostgresOrderRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ---------------------------------------------------------------- create

    @Override
    @Transactional
    public Order create(int customerId, LocalDateTime pickupTime, List<CreateOrderItem> items) {
        Map<Integer, Integer> quantities = quantityPerProduct(items);

        if (!exists("SELECT 1 FROM customer WHERE customer_id = ?", customerId)) {
            throw new NotFoundException("Customer " + customerId + " does not exist");
        }

        // Click and collect only: every order has a pickup time, there is no delivery
        int orderId = jdbc.queryForObject(
                "INSERT INTO orders (customer_id, status, pickup_time) VALUES (?, ?, ?) RETURNING order_id",
                Integer.class,
                customerId, toDb(OrderStatus.PENDING), Timestamp.valueOf(pickupTime));

        for (Map.Entry<Integer, Integer> item : quantities.entrySet()) {
            BigDecimal price = reserveStock(item.getKey(), item.getValue(), 0);
            jdbc.update("INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)",
                    orderId, item.getKey(), item.getValue(), price);
        }

        // Same transaction, so it already sees the new rows
        return findById(orderId).orElseThrow();
    }

    // The same product twice in one request becomes one row (order_item has PRIMARY KEY order_id+product_id).
    // Sorted by product id, so two orders at the same moment lock the products in the same order (no deadlock).
    private static Map<Integer, Integer> quantityPerProduct(List<CreateOrderItem> items) {
        Map<Integer, Integer> quantities = new TreeMap<>();
        for (CreateOrderItem item : items) {
            quantities.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }
        return quantities;
    }

    // Reserves the quantity and returns the current price of the product.
    // alreadyInOrder is what this order has reserved before (0 for a new order), only used in the message.
    // The WHERE makes the database itself refuse when there is not enough free stock.
    // Throwing here rolls back the whole order, including the rows inserted before.
    private BigDecimal reserveStock(int productId, int quantity, int alreadyInOrder) {
        List<BigDecimal> price = jdbc.query(
                "UPDATE product SET reserved = reserved + ? "
                        + "WHERE product_id = ? AND stock - reserved >= ? RETURNING price",
                (row, rowNum) -> row.getBigDecimal("price"),
                quantity, productId, quantity);
        if (!price.isEmpty()) {
            return price.get(0);
        }

        // Nothing updated: either the product does not exist or there is not enough stock
        List<String> notEnough = jdbc.query(
                "SELECT name, stock - reserved AS available FROM product WHERE product_id = ?",
                (row, rowNum) -> "Not enough stock for " + row.getString("name")
                        + ": " + (row.getInt("available") + alreadyInOrder) + " available, "
                        + (quantity + alreadyInOrder) + " ordered",
                productId);
        if (notEnough.isEmpty()) {
            throw new NotFoundException("Product " + productId + " does not exist");
        }
        throw new BusinessRuleException(notEnough.get(0));
    }

    // ------------------------------------------------------------------ read

    @Override
    @Transactional(readOnly = true) // both queries see the same data
    public List<Order> findAll() {
        return findWhere("");
    }

    // Orders whose pickup_time is on that day.
    // "From midnight to the next midnight" instead of DATE(pickup_time) = ?, so PostgreSQL
    // could use an index on pickup_time
    @Override
    @Transactional(readOnly = true)
    public List<Order> findPickupOn(LocalDate day) {
        return findWhere("WHERE o.pickup_time >= ? AND o.pickup_time < ? ",
                Timestamp.valueOf(day.atStartOfDay()),
                Timestamp.valueOf(day.plusDays(1).atStartOfDay()));
    }

    // Order history of one customer. Uses the index idx_orders_customer.
    @Override
    @Transactional(readOnly = true)
    public List<Order> findByCustomer(int customerId) {
        return findWhere("WHERE o.customer_id = ? ", customerId);
    }

    // Loads the orders that match the WHERE clause (newest first) and their items.
    // The items query reuses the same WHERE, so it only loads items of those orders.
    private List<Order> findWhere(String where, Object... args) {
        Map<Integer, Order.Builder> orders = new LinkedHashMap<>();
        jdbc.query(SELECT_ORDERS + where + "ORDER BY o.order_date DESC, o.order_id DESC", row -> {
            orders.put(row.getInt("order_id"), toOrderBuilder(row));
        }, args);
        if (orders.isEmpty()) {
            return new ArrayList<>();
        }

        jdbc.query(SELECT_ITEMS + "WHERE oi.order_id IN (SELECT o.order_id FROM orders o " + where + ") "
                + "ORDER BY oi.order_id, p.name", row -> {
            Order.Builder order = orders.get(row.getInt("order_id"));
            if (order != null) {
                order.addItems(toItem(row));
            }
        }, args);

        List<Order> result = new ArrayList<>();
        for (Order.Builder order : orders.values()) {
            result.add(withTotal(order));
        }
        return result;
    }

    @Override
    public Optional<Order> findById(int id) {
        List<Order.Builder> found = jdbc.query(SELECT_ORDERS + "WHERE o.order_id = ?",
                (row, rowNum) -> toOrderBuilder(row), id);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        Order.Builder order = found.get(0);
        jdbc.query(SELECT_ITEMS + "WHERE oi.order_id = ? ORDER BY p.name", row -> {
            order.addItems(toItem(row));
        }, id);
        return Optional.of(withTotal(order));
    }

    // ---------------------------------------------------------------- update

    @Override
    @Transactional
    public Order update(int id, LocalDateTime pickupTime, List<CreateOrderItem> items) {
        // This also locks the order row, so an employee cannot accept it while we change the items
        int changed = jdbc.update("UPDATE orders SET pickup_time = ? WHERE order_id = ? AND status = ?",
                Timestamp.valueOf(pickupTime), id, toDb(OrderStatus.PENDING));
        if (changed == 0) {
            throw new BusinessRuleException("Order " + id + " was changed by someone else, reload and try again");
        }

        Map<Integer, Integer> before = new TreeMap<>();
        jdbc.query("SELECT product_id, quantity FROM order_item WHERE order_id = ?", row -> {
            before.put(row.getInt("product_id"), row.getInt("quantity"));
        }, id);
        Map<Integer, Integer> after = quantityPerProduct(items);

        // Every product that is in the old or the new version of the order
        Map<Integer, Integer> all = new TreeMap<>(before);
        all.putAll(after);
        for (int productId : all.keySet()) {
            changeItem(id, productId, before.getOrDefault(productId, 0), after.getOrDefault(productId, 0));
        }

        return findById(id).orElseThrow();
    }

    // Moves one product of an order from the old to the new quantity (0 = not in the order).
    // A product that was already in the order keeps the price from when it was ordered.
    private void changeItem(int orderId, int productId, int before, int after) {
        if (after == before) {
            return;
        }

        BigDecimal price = null;
        if (after > before) {
            price = reserveStock(productId, after - before, before);
        } else {
            jdbc.update("UPDATE product SET reserved = reserved - ? WHERE product_id = ?",
                    before - after, productId);
        }

        if (before == 0) {
            jdbc.update("INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)",
                    orderId, productId, after, price);
        } else if (after == 0) {
            jdbc.update("DELETE FROM order_item WHERE order_id = ? AND product_id = ?", orderId, productId);
        } else {
            jdbc.update("UPDATE order_item SET quantity = ? WHERE order_id = ? AND product_id = ?",
                    after, orderId, productId);
        }
    }

    @Override
    @Transactional
    public Order updateStatus(int id, OrderStatus from, OrderStatus to, Integer employeeId, String declineReason) {
        if (employeeId != null && !exists("SELECT 1 FROM employee WHERE employee_id = ?", employeeId)) {
            throw new NotFoundException("Employee " + employeeId + " does not exist");
        }

        // "AND status = ?" makes sure nobody changed the order since we read it.
        // SqlParameterValue tells PostgreSQL the type when the value is null.
        int changed = jdbc.update(
                "UPDATE orders SET status = ?, handled_by = COALESCE(?, handled_by), decline_reason = ? "
                        + "WHERE order_id = ? AND status = ?",
                toDb(to),
                new SqlParameterValue(Types.INTEGER, employeeId),
                new SqlParameterValue(Types.VARCHAR, to == OrderStatus.DECLINED ? declineReason : null),
                id,
                toDb(from));
        if (changed == 0) {
            throw new BusinessRuleException("Order " + id + " was changed by someone else, reload and try again");
        }

        updateStock(id, to);
        return findById(id).orElseThrow();
    }

    private void updateStock(int orderId, OrderStatus to) {
        String sql;
        if (to == OrderStatus.DECLINED || to == OrderStatus.CANCELLED) {
            sql = "UPDATE product p SET reserved = p.reserved - oi.quantity "
                    + "FROM order_item oi WHERE oi.order_id = ? AND oi.product_id = p.product_id";
        } else if (to == OrderStatus.COMPLETED) {
            sql = "UPDATE product p SET stock = p.stock - oi.quantity, reserved = p.reserved - oi.quantity "
                    + "FROM order_item oi WHERE oi.order_id = ? AND oi.product_id = p.product_id";
        } else {
            return; // ACCEPTED: items stay reserved
        }
        jdbc.update(sql, orderId);
    }

    private boolean exists(String sql, int id) {
        return !jdbc.queryForList(sql, Integer.class, id).isEmpty();
    }

    // --------------------------------------------------------------- mapping

    // One row of the orders query -> protobuf Order (items are added afterwards)
    private Order.Builder toOrderBuilder(ResultSet row) throws SQLException {
        Order.Builder order = Order.newBuilder()
                .setId(row.getInt("order_id"))
                .setCustomerId(row.getInt("customer_id"))
                .setCustomerName(row.getString("first_name") + " " + row.getString("last_name"))
                .setHandledBy(row.getInt("handled_by")) // NULL becomes 0
                .setOrderDate(row.getTimestamp("order_date").toLocalDateTime().format(DATE_TIME))
                .setStatus(OrderStatus.valueOf(row.getString("status").toUpperCase()));

        // protobuf strings cannot be null, so optional columns are only set when present
        Timestamp pickup = row.getTimestamp("pickup_time");
        if (pickup != null) {
            order.setPickupTime(pickup.toLocalDateTime().format(PICKUP_TIME));
        }
        String reason = row.getString("decline_reason");
        if (reason != null) {
            order.setDeclineReason(reason);
        }
        return order;
    }

    private OrderItem toItem(ResultSet row) throws SQLException {
        return OrderItem.newBuilder()
                .setProductId(row.getInt("product_id"))
                .setProductName(row.getString("name"))
                .setQuantity(row.getInt("quantity"))
                .setUnitPrice(row.getBigDecimal("unit_price").doubleValue())
                .build();
    }

    // Total is calculated with BigDecimal so cents add up exactly
    private Order withTotal(Order.Builder order) {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : order.getItemsList()) {
            total = total.add(BigDecimal.valueOf(item.getUnitPrice()).multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return order.setTotal(total.doubleValue()).build();
    }

    // The database stores "Pending", "Accepted"...; the proto enum uses PENDING, ACCEPTED...
    private static String toDb(Enum<?> value) {
        String name = value.name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
