package viahardware.server.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class DatabaseConnection {

    private static final List<String> REQUIRED_TABLES =
        List.of("customer", "employee", "category", "product", "orders", "order_item");

    private static DatabaseConnection instance;

    private static DatabaseConfig config;

    // Private constructor prevents other classes from creating instances
    private DatabaseConnection(DatabaseConfig config) {
        this.config = config;
    }

    // Singleton: only one DatabaseConnection manager
    public static synchronized DatabaseConnection getInstance(DatabaseConfig config) {
        if (instance == null) {
            instance = new DatabaseConnection(config);
        }

        return instance;
    }

    // Creates a new JDBC connection whenever called
    public static Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(
            config.url(),
            config.user(),
            config.password()
        );

        connection.setSchema(config.schema());

        return connection;
    }

    // Checks database connection and required tables
    public void checkConnection() {

        String sql = """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = ?
                AND table_name = ?
                """;

        try (Connection connection = getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            for (String table : REQUIRED_TABLES) {

                statement.setString(1, config.schema());
                statement.setString(2, table);

                try (ResultSet row = statement.executeQuery()) {

                    row.next();

                    if (row.getInt(1) == 0) {
                        throw new IllegalStateException(
                            "Table " + config.schema() + "." + table
                                + " does not exist. Run schema.sql manually."
                        );
                    }
                }
            }

            System.out.println(
                "Connected to " + config.url()
                    + ", schema " + config.schema()
            );

        } catch (SQLException e) {

            throw new IllegalStateException(
                "Could not connect to PostgreSQL at "
                    + config.url()
                    + " as user '" + config.user()
                    + "'. Check PostgreSQL and db.properties. ("
                    + e.getMessage() + ")",
                e
            );
        }
    }
}
