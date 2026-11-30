package viahardware.server.database;

import viahardware.grpc.CreateOrderItem;
import viahardware.grpc.DeliveryType;
import viahardware.grpc.Order;
import viahardware.grpc.OrderItem;
import viahardware.grpc.OrderStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Stores orders in the PostgreSQL tables from schema.sql:
//   orders      one row per order
//   order_item  one row per product in an order (with the price at order time)
//   product     stock / reserved are updated when orders change status
//   customer    used for the customer name
//
// Stock rules:
//   new order              -> reserved += quantity  (fails if stock - reserved is too low)
//   declined or cancelled  -> reserved -= quantity  (items go back on the shelf)
//   completed              -> stock -= quantity, reserved -= quantity (items left the shop)
//
// Anything that changes more than one row runs in a transaction, so it either
// fully happens or not at all. PreparedStatement with ? placeholders is used
// everywhere to prevent SQL injection.
public class PostgresOrderRepository implements OrderRepository {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter PICKUP_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String SELECT_ORDERS =
            "SELECT o.order_id, o.customer_id, c.first_name, c.last_name, o.handled_by, o.order_date, "
                    + "o.status, o.delivery_type, o.delivery_address, o.pickup_time, o.decline_reason "
                    + "FROM orders o JOIN customer c ON c.customer_id = o.customer_id ";

    private static final String SELECT_ITEMS =
            "SELECT oi.order_id, oi.product_id, p.name, oi.quantity, oi.unit_price "
                    + "FROM order_item oi JOIN product p ON p.product_id = oi.product_id ";

    private final DatabaseConnection database;

    public PostgresOrderRepository(DatabaseConnection database) {
        this.database = database;
    }

    // ---------------------------------------------------------------- create

    @Override
    public Order create(int customerId, DeliveryType deliveryType, String deliveryAddress,
                        LocalDateTime pickupTime, List<CreateOrderItem> items) {
        // The same product twice in one request becomes one row (order_item has PRIMARY KEY order_id+product_id)
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        for (CreateOrderItem item : items) {
            quantities.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }

        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false); // start transaction
            try {
                requireCustomer(connection, customerId);
                int orderId = insertOrder(connection, customerId, deliveryType, deliveryAddress, pickupTime);
                for (Map.Entry<Integer, Integer> item : quantities.entrySet()) {
                    BigDecimal price = reserveStock(connection, item.getKey(), item.getValue());
                    insertItem(connection, orderId, item.getKey(), item.getValue(), price);
                }
                connection.commit();
                return findById(connection, orderId).orElseThrow();
            } catch (SQLException | RuntimeException e) {
                connection.rollback(); // undo everything from this order
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not create order", e);
        }
    }

    private void requireCustomer(Connection connection, int customerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM customer WHERE customer_id = ?")) {
            statement.setInt(1, customerId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    throw new NotFoundException("Customer " + customerId + " does not exist");
                }
            }
        }
    }

    private int insertOrder(Connection connection, int customerId, DeliveryType deliveryType,
                            String deliveryAddress, LocalDateTime pickupTime) throws SQLException {
        String sql = "INSERT INTO orders (customer_id, status, delivery_type, delivery_address, pickup_time) "
                + "VALUES (?, ?, ?, ?, ?) RETURNING order_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            statement.setString(2, toDb(OrderStatus.PENDING));
            statement.setString(3, toDb(deliveryType));
            statement.setString(4, deliveryType == DeliveryType.DELIVERY ? deliveryAddress : null);
            statement.setTimestamp(5, deliveryType == DeliveryType.PICKUP ? Timestamp.valueOf(pickupTime) : null);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getInt("order_id");
            }
        }
    }

    // Reserves the quantity and returns the current price of the product.
    // The WHERE makes the database itself refuse when there is not enough free stock.
    private BigDecimal reserveStock(Connection connection, int productId, int quantity) throws SQLException {
        String sql = "UPDATE product SET reserved = reserved + ? "
                + "WHERE product_id = ? AND stock - reserved >= ? RETURNING price";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, quantity);
            statement.setInt(2, productId);
            statement.setInt(3, quantity);
            try (ResultSet row = statement.executeQuery()) {
                if (row.next()) {
                    return row.getBigDecimal("price");
                }
            }
        }
        // Nothing updated: either the product does not exist or there is not enough stock
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT name, stock - reserved AS available FROM product WHERE product_id = ?")) {
            statement.setInt(1, productId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    throw new NotFoundException("Product " + productId + " does not exist");
                }
                throw new BusinessRuleException("Not enough stock for " + row.getString("name")
                        + ": " + row.getInt("available") + " available, " + quantity + " ordered");
            }
        }
    }

    private void insertItem(Connection connection, int orderId, int productId, int quantity, BigDecimal price)
            throws SQLException {
        String sql = "INSERT INTO order_item (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, orderId);
            statement.setInt(2, productId);
            statement.setInt(3, quantity);
            statement.setBigDecimal(4, price);
            statement.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ read

    @Override
    public List<Order> findAll() {
        try (Connection connection = database.getConnection()) {
            Map<Integer, Order.Builder> orders = new LinkedHashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(SELECT_ORDERS + "ORDER BY o.order_id");
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    orders.put(rows.getInt("order_id"), toOrderBuilder(rows));
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(SELECT_ITEMS + "ORDER BY oi.order_id, p.name");
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    Order.Builder order = orders.get(rows.getInt("order_id"));
                    if (order != null) {
                        order.addItems(toItem(rows));
                    }
                }
            }
            List<Order> result = new ArrayList<>();
            for (Order.Builder order : orders.values()) {
                result.add(withTotal(order));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load orders", e);
        }
    }

    @Override
    public Optional<Order> findById(int id) {
        try (Connection connection = database.getConnection()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load order " + id, e);
        }
    }

    private Optional<Order> findById(Connection connection, int id) throws SQLException {
        Order.Builder order;
        try (PreparedStatement statement = connection.prepareStatement(SELECT_ORDERS + "WHERE o.order_id = ?")) {
            statement.setInt(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                order = toOrderBuilder(row);
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                SELECT_ITEMS + "WHERE oi.order_id = ? ORDER BY p.name")) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    order.addItems(toItem(rows));
                }
            }
        }
        return Optional.of(withTotal(order));
    }

    // ---------------------------------------------------------------- update

    @Override
    public Order updateStatus(int id, OrderStatus from, OrderStatus to, Integer employeeId, String declineReason) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false); // start transaction
            try {
                if (employeeId != null) {
                    requireEmployee(connection, employeeId);
                }
                // "AND status = ?" makes sure nobody changed the order since we read it
                String sql = "UPDATE orders SET status = ?, handled_by = COALESCE(?, handled_by), decline_reason = ? "
                        + "WHERE order_id = ? AND status = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, toDb(to));
                    if (employeeId != null) {
                        statement.setInt(2, employeeId);
                    } else {
                        statement.setNull(2, Types.INTEGER);
                    }
                    statement.setString(3, to == OrderStatus.DECLINED ? declineReason : null);
                    statement.setInt(4, id);
                    statement.setString(5, toDb(from));
                    if (statement.executeUpdate() == 0) {
                        throw new BusinessRuleException("Order " + id + " was changed by someone else, reload and try again");
                    }
                }
                updateStock(connection, id, to);
                connection.commit();
                return findById(connection, id).orElseThrow();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not update order " + id, e);
        }
    }

    private void requireEmployee(Connection connection, int employeeId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM employee WHERE employee_id = ?")) {
            statement.setInt(1, employeeId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    throw new NotFoundException("Employee " + employeeId + " does not exist");
                }
            }
        }
    }

    private void updateStock(Connection connection, int orderId, OrderStatus to) throws SQLException {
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
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, orderId);
            statement.executeUpdate();
        }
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
                .setStatus(OrderStatus.valueOf(row.getString("status").toUpperCase()))
                .setDeliveryType(DeliveryType.valueOf(row.getString("delivery_type").toUpperCase()));

        // protobuf strings cannot be null, so optional columns are only set when present
        String address = row.getString("delivery_address");
        if (address != null) {
            order.setDeliveryAddress(address);
        }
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

    // The database stores "Pending", "Delivery"...; the proto enums are PENDING, DELIVERY...
    private static String toDb(Enum<?> value) {
        String name = value.name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
