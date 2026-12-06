package viahardware.server.database;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

// Runs once when the server starts, before the gRPC port opens.
// Only checks the connection and that the tables exist (stops the server with a clear error if not).
// It never runs schema.sql - run that by hand when you want a fresh database.
@Component
public class DatabaseCheck implements InitializingBean {

    private static final List<String> REQUIRED_TABLES =
            List.of("customer", "employee", "category", "product", "product_specification", "orders", "order_item");

    private final JdbcTemplate jdbc;
    private final String url;
    private final String user;
    private final String schema;

    public DatabaseCheck(JdbcTemplate jdbc,
                         @Value("${spring.datasource.url}") String url,
                         @Value("${spring.datasource.username}") String user,
                         @Value("${spring.datasource.hikari.schema}") String schema) {
        this.jdbc = jdbc;
        this.url = url;
        this.user = user;
        this.schema = schema;
    }

    @Override
    public void afterPropertiesSet() {
        String sql = """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = ?
                AND table_name = ?
                """;
        try {
            for (String table : REQUIRED_TABLES) {
                Integer count = jdbc.queryForObject(sql, Integer.class, schema, table);
                if (count == null || count == 0) {
                    throw new IllegalStateException(
                            "Table " + schema + "." + table + " does not exist. Run schema.sql manually.");
                }
            }
        } catch (DataAccessException e) {
            throw new IllegalStateException(
                    "Could not connect to PostgreSQL at " + url + " as user '" + user
                            + "'. Check PostgreSQL and db.properties. (" + e.getMostSpecificCause().getMessage() + ")",
                    e);
        }
        System.out.println("Connected to " + url + ", schema " + schema);
    }
}
