package viahardware.server.model.DAO;

import viahardware.grpc.Category;
import viahardware.server.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Reads the product categories from the category table
public class CategoryDAO
{
    private static CategoryDAO instance;

    private CategoryDAO()
    {
    }

    public static synchronized CategoryDAO getInstance()
    {
        if (instance == null) {
            instance = new CategoryDAO();
        }
        return instance;
    }

    public List<Category> findAll() throws SQLException
    {
        String sql = "SELECT category_id, name FROM category ORDER BY category_id";

        try (Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet row = statement.executeQuery()) {

            List<Category> categories = new ArrayList<>();
            while (row.next()) {
                categories.add(Category.newBuilder()
                    .setId(row.getInt("category_id"))
                    .setName(row.getString("name"))
                    .build());
            }
            return categories;
        }
    }
}
