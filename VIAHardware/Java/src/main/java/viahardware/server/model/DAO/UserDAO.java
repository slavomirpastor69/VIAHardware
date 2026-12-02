package viahardware.server.model.DAO;

import viahardware.server.database.DatabaseConnection;
import viahardware.server.model.User.UserAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

// Looks up customers and employees by username for login
public class UserDAO
{
    private static UserDAO instance;

    private UserDAO()
    {
    }

    public static synchronized UserDAO getInstance()
    {
        if (instance == null) {
            instance = new UserDAO();
        }
        return instance;
    }

    public Optional<UserAccount> findCustomer(String username) throws SQLException
    {
        return find("""
            SELECT customer_id AS id, username, first_name, last_name, password
            FROM customer
            WHERE username = ?
            """, username);
    }

    public Optional<UserAccount> findEmployee(String username) throws SQLException
    {
        return find("""
            SELECT employee_id AS id, username, first_name, last_name, password
            FROM employee
            WHERE username = ?
            """, username);
    }

    private Optional<UserAccount> find(String sql, String username) throws SQLException
    {
        try (Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UserAccount(
                    row.getInt("id"),
                    row.getString("username"),
                    row.getString("first_name"),
                    row.getString("last_name"),
                    row.getString("password")
                ));
            }
        }
    }
}
