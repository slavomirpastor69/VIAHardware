package viahardware.server.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

// Hands out JDBC connections to PostgreSQL, already pointed at our schema.
// Every repository method opens its own connection in a try-with-resources,
// so connections are always closed again, even when something fails.
public class DatabaseConnection {

    // Tables the server needs. They are created by running schema.sql by hand.
    private static final List<String> REQUIRED_TABLES =
            List.of("customer", "employee", "category", "product", "orders", "order_item");

    private final DatabaseConfig config;

    public DatabaseConnection(DatabaseConfig config) {
        this.config = config;
    }

    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(config.url(), config.user(), config.password());
        connection.setSchema(config.schema()); // so "orders" means viahardware.orders
        return connection;
    }

    // Called once at startup. It only CHECKS the database, it never changes it:
    // the connection must work and all tables from schema.sql must exist.
    // (schema.sql starts with DROP SCHEMA, so it must never run automatically.)
    public void checkConnection() {
        String sql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name = ?";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (String table : REQUIRED_TABLES) {
                statement.setString(1, config.schema());
                statement.setString(2, table);
                try (ResultSet row = statement.executeQuery()) {
                    row.next();
                    if (row.getInt(1) == 0) {
                        throw new IllegalStateException("Table " + config.schema() + "." + table
                                + " does not exist. Run src/main/resources/schema.sql once in IntelliJ/DataGrip/pgAdmin.");
                    }
                }
            }
            System.out.println("Connected to " + config.url() + ", schema " + config.schema());
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Could not connect to PostgreSQL at " + config.url()
                            + " as user '" + config.user() + "'. Is PostgreSQL running and is the password in db.properties right? ("
                            + e.getMessage() + ")", e);
        }
    }
}
