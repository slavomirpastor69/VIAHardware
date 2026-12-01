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
        String userSql = """
            INSERT INTO customer
            (first_name, last_name, username, password, street, postal_code, city, date_Of_Birth, gender, age)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        String customerSql = """
            INSERT INTO customer
            (customer_id)
            VALUES (?)
            """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement userStatement = connection.prepareStatement(userSql, Statement.RETURN_GENERATED_KEYS);
                PreparedStatement customerStatement = connection.prepareStatement(customerSql)) {

                userStatement.setString(1, customer.getFirstName());
                userStatement.setString(2, customer.getLastName());
                userStatement.setObject(3, customer.getUsername());
                userStatement.setString(4, customer.getPassword());
                userStatement.setString(5, customer.getAddress().getStreet());
                userStatement.setInt(6, customer.getAddress().getPostalCode());
                userStatement.setString(7, customer.getAddress().getCity());
                userStatement.setObject(8, customer.getDateOfBirth());
                userStatement.setString(9, customer.getGender());
                userStatement.setInt(10, customer.getAge());

                userStatement.executeUpdate();

                try (ResultSet rs = userStatement.getGeneratedKeys()) {
                    if (rs.next()) {
                        int generatedUserId = rs.getInt(1);
                        customerStatement.setInt(1, generatedUserId);
                        customerStatement.executeUpdate();
                        connection.commit();
                        customer.setCustomerId(generatedUserId);
                        return customer;
                    }
                }

                connection.rollback();
                throw new SQLException("Could not create customer: no generated user id returned.");
            }
            catch (Exception e) {
                connection.rollback();
                throw e;
            }
        }
    }

}
