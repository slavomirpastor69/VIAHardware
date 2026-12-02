package viahardware.server.database;

import viahardware.grpc.Product;
import viahardware.grpc.Specification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Reads products from the product table in schema.sql (read only).
public class PostgresProductRepository implements ProductRepository {

    private static final String SELECT_PRODUCTS =
            "SELECT product_id, category_id, name, brand, description, image_url, price, stock, reserved "
                    + "FROM product ";

    private static final String SELECT_SPECIFICATIONS =
            "SELECT name, value FROM product_specification WHERE product_id = ? ORDER BY position";

    private final DatabaseConnection database;

    public PostgresProductRepository(DatabaseConnection database) {
        this.database = database;
    }

    @Override
    public List<Product> findAll(int categoryId) {
        String sql = SELECT_PRODUCTS + (categoryId > 0 ? "WHERE category_id = ? " : "") + "ORDER BY product_id";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (categoryId > 0) {
                statement.setInt(1, categoryId);
            }
            List<Product> products = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    products.add(toProduct(rows));
                }
            }
            return products;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load products", e);
        }
    }

    // One product with its detailed specification (rows of product_specification, in order)
    @Override
    public Optional<Product> findById(int id) {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_PRODUCTS + "WHERE product_id = ?");
             PreparedStatement specStatement = connection.prepareStatement(SELECT_SPECIFICATIONS)) {
            statement.setInt(1, id);
            Product product;
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                product = toProduct(row);
            }

            specStatement.setInt(1, id);
            Product.Builder withSpecs = product.toBuilder();
            try (ResultSet rows = specStatement.executeQuery()) {
                while (rows.next()) {
                    withSpecs.addSpecifications(Specification.newBuilder()
                            .setName(rows.getString("name"))
                            .setValue(rows.getString("value")));
                }
            }
            return Optional.of(withSpecs.build());
        } catch (SQLException e) {
            throw new DataAccessException("Could not load product " + id, e);
        }
    }

    // One row of product -> protobuf Product (protobuf strings cannot be null)
    private Product toProduct(ResultSet row) throws SQLException {
        Product.Builder product = Product.newBuilder()
                .setId(row.getInt("product_id"))
                .setCategoryId(row.getInt("category_id"))
                .setName(row.getString("name"))
                .setBrand(row.getString("brand"))
                .setPrice(row.getBigDecimal("price").doubleValue())
                .setStock(row.getInt("stock"))
                .setReserved(row.getInt("reserved"));
        if (row.getString("description") != null) {
            product.setDescription(row.getString("description"));
        }
        if (row.getString("image_url") != null) {
            product.setImageUrl(row.getString("image_url"));
        }
        return product.build();
    }
}
