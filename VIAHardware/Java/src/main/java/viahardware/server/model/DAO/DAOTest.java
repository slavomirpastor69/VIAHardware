package viahardware.server.model.DAO;

import viahardware.server.database.DatabaseConfig;
import viahardware.server.database.DatabaseConnection;
import viahardware.server.model.User.Address;
import viahardware.server.model.User.Customer;

import java.sql.SQLException;
import java.time.LocalDate;

public class DAOTest
{
    public static void main(String[] args) throws SQLException
    {
        try
        {
            DatabaseConfig config = new DatabaseConfig();

            DatabaseConnection database = DatabaseConnection.getInstance(config);

            database.checkConnection();

            CustomerDAO customerDAO = CustomerDAO.getInstance();

            String firstName="Test";
            String lastName="Person";
            String password = "362304aA";
            String gender = "Male";
            String street = "TestStreet 1";
            int postalCode = 0000;
            String city = "TestCity";
            Address address = new Address(street, city, postalCode);
            LocalDate dateOfBirth = LocalDate.of(2000, 1, 1);
            String username = "test";

            Customer customer = new Customer(
                firstName,
                lastName,
                username,
                password,
                address,
                dateOfBirth,
                gender
            );

            customerDAO.createCustomer(customer);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
