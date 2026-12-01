package viahardware.server.model.DAO;

import viahardware.server.database.DatabaseConnection;
import viahardware.server.model.User.Customer;

import java.sql.*;

public class CustomerDAO
{
    private static CustomerDAO instance;

    private CustomerDAO()
    {
    }

    public static CustomerDAO getInstance()
    {
        if (instance == null) {
            instance = new CustomerDAO();
        }
        return instance;
    }

    public Customer createCustomer(Customer customer) throws SQLException {
        String sql = """
        INSERT INTO customer
        (first_name, last_name, username, password, street, postal_code, city, date_of_birth, gender, age)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                statement.setString(1, customer.getFirstName());
                statement.setString(2, customer.getLastName());
                statement.setString(3, customer.getUsername());
                statement.setString(4, customer.getPassword());
                statement.setString(5, customer.getAddress().getStreet());
                statement.setInt(6, customer.getAddress().getPostalCode());
                statement.setString(7, customer.getAddress().getCity());
                statement.setObject(8, customer.getDateOfBirth());
                statement.setString(9, customer.getGender());
                statement.setInt(10, customer.getAge());

                statement.executeUpdate();

                try (ResultSet rs = statement.getGeneratedKeys()) {
                    if (rs.next()) {
                        int generatedCustomerId = rs.getInt(1);

                        customer.setCustomerId(generatedCustomerId);

                        connection.commit();

                        return customer;
                    }
                }

                connection.rollback();
                throw new SQLException("Could not create customer: no generated ID returned.");

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public boolean usernameExists(String username) throws SQLException {
        String sql = "SELECT 1 FROM customer WHERE username = ?";

        try (Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

}
