package viahardware.server.data;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import viahardware.server.model.Address;
import viahardware.server.model.Customer;
import viahardware.server.model.UserAccount;
import viahardware.server.exception.BusinessRuleException;
import viahardware.server.exception.NotFoundException;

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

    // One full row of customer -> Customer (password is the hash)
    private static final RowMapper<Customer> CUSTOMER = (row, rowNum) -> {
        java.sql.Date dateOfBirth = row.getDate("date_of_birth");
        return new Customer(
                row.getString("first_name"),
                row.getString("last_name"),
                row.getString("username"),
                row.getString("password"),
                new Address(row.getString("street"), row.getString("city"), postalCode(row.getString("postal_code"))),
                dateOfBirth == null ? null : dateOfBirth.toLocalDate(),
                row.getString("gender"),
                row.getInt("customer_id"));
    };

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

    @Override
    public Optional<Customer> findCustomerById(int customerId) {
        return jdbc.query("""
                SELECT customer_id, first_name, last_name, username, password,
                       street, city, postal_code, date_of_birth, gender
                FROM customer
                WHERE customer_id = ?
                """, CUSTOMER, customerId).stream().findFirst();
    }

    // The username is never changed here. A null password keeps the one already saved.
    @Override
    public Customer updateCustomer(Customer customer) {
        int rowsChanged = jdbc.update("""
                UPDATE customer
                SET first_name = ?, last_name = ?, password = COALESCE(?, password),
                    street = ?, postal_code = ?, city = ?,
                    date_of_birth = ?, gender = ?, age = ?
                WHERE customer_id = ?
                """,
                customer.getFirstName(),
                customer.getLastName(),
                customer.getPassword(),
                customer.getAddress().getStreet(),
                String.valueOf(customer.getAddress().getPostalCode()), // postal_code is VARCHAR
                customer.getAddress().getCity(),
                customer.getDateOfBirth(),
                customer.getGender(),
                customer.getAge(),
                customer.getCustomerId());   // last ? = the WHERE

        if (rowsChanged == 0) {
            throw new NotFoundException("Customer " + customer.getCustomerId() + " does not exist");
        }
        return customer;
    }

    @Override
    public void deleteCustomer(int customerId) {
        try {
            int rowsChanged = jdbc.update("DELETE FROM customer WHERE customer_id = ?", customerId);

            if (rowsChanged == 0) {
                throw new NotFoundException("Customer " + customerId + " does not exist");
            }
        } catch (DataIntegrityViolationException e) {
            // orders.customer_id is ON DELETE RESTRICT, so a customer with orders cannot be removed
            throw new BusinessRuleException("Customer " + customerId + " has orders and cannot be deleted");
        }
    }

    // postal_code is VARCHAR in the database but an int in Address
    private static int postalCode(String text) {
        try {
            return text == null ? 0 : Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
