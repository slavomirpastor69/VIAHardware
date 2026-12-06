package viahardware.server.database;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import viahardware.server.model.User.Customer;
import viahardware.server.model.User.UserAccount;

import java.util.Optional;

// Reads and saves customers and employees (tables customer and employee in schema.sql).
@Repository
public class PostgresUserRepository implements UserRepository {

    // One row with the columns id, username, first_name, last_name, password -> UserAccount
    private static final RowMapper<UserAccount> USER_ACCOUNT = (row, rowNum) -> new UserAccount(
            row.getInt("id"),
            row.getString("username"),
            row.getString("first_name"),
            row.getString("last_name"),
            row.getString("password"));

    private final JdbcTemplate jdbc;

    public PostgresUserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<UserAccount> findCustomer(String username) {
        return jdbc.query("""
                SELECT customer_id AS id, username, first_name, last_name, password
                FROM customer
                WHERE username = ?
                """, USER_ACCOUNT, username).stream().findFirst();
    }

    @Override
    public Optional<UserAccount> findEmployee(String username) {
        return jdbc.query("""
                SELECT employee_id AS id, username, first_name, last_name, password
                FROM employee
                WHERE username = ?
                """, USER_ACCOUNT, username).stream().findFirst();
    }

    @Override
    public boolean customerUsernameExists(String username) {
        return !jdbc.queryForList("SELECT 1 FROM customer WHERE username = ?", Integer.class, username).isEmpty();
    }

    @Override
    public Customer createCustomer(Customer customer) {
        try {
            int customerId = jdbc.queryForObject("""
                    INSERT INTO customer
                    (first_name, last_name, username, password, street, postal_code, city, date_of_birth, gender, age)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    RETURNING customer_id
                    """,
                    Integer.class,
                    customer.getFirstName(),
                    customer.getLastName(),
                    customer.getUsername(),
                    customer.getPassword(),
                    customer.getAddress().getStreet(),
                    String.valueOf(customer.getAddress().getPostalCode()), // postal_code is VARCHAR
                    customer.getAddress().getCity(),
                    customer.getDateOfBirth(),
                    customer.getGender(),
                    customer.getAge());

            customer.setCustomerId(customerId);
            return customer;
        } catch (DuplicateKeyException e) {
            // two people registered the same username at the same moment (username is UNIQUE)
            throw new BusinessRuleException("Username already exists");
        }
    }
}
