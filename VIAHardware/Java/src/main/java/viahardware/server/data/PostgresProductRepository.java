package viahardware.server.data;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import viahardware.grpc.Category;
import viahardware.grpc.Product;
import viahardware.grpc.Specification;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// Reads categories and products from the tables in schema.sql (read only).
// JdbcTemplate opens and closes the connection, statement and result set for us;
// each lambda only turns one row into a protobuf object.
@Repository
public class PostgresProductRepository implements ProductRepository {

    private static final String SELECT_PRODUCTS =
            "SELECT product_id, category_id, name, brand, description, image_url, image_source, price, stock, reserved "
                    + "FROM product ";

    private static final String SELECT_SPECIFICATIONS =
            "SELECT name, value FROM product_specification WHERE product_id = ? ORDER BY position";

    private final JdbcTemplate jdbc;

    public PostgresProductRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Category> findCategories() {
        return jdbc.query("SELECT category_id, name FROM category ORDER BY category_id",
                (row, rowNum) -> Category.newBuilder()
                        .setId(row.getInt("category_id"))
                        .setName(row.getString("name"))
                        .build());
    }

    @Override
    public List<Product> findAll(int categoryId) {
        if (categoryId > 0) {
            return jdbc.query(SELECT_PRODUCTS + "WHERE category_id = ? ORDER BY product_id", this::toProduct, categoryId);
        }
        return jdbc.query(SELECT_PRODUCTS + "ORDER BY product_id", this::toProduct);
    }

    // One product with its detailed specification (rows of product_specification, in order)
    @Override
    public Optional<Product> findById(int id) {
        List<Product> found = jdbc.query(SELECT_PRODUCTS + "WHERE product_id = ?", this::toProduct, id);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        List<Specification> specifications = jdbc.query(SELECT_SPECIFICATIONS,
                (row, rowNum) -> Specification.newBuilder()
                        .setName(row.getString("name"))
                        .setValue(row.getString("value"))
                        .build(),
                id);

        return Optional.of(found.get(0).toBuilder()
                .addAllSpecifications(specifications)
                .build());
    }

    // One row of product -> protobuf Product (protobuf strings cannot be null)
    private Product toProduct(ResultSet row, int rowNum) throws SQLException {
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
        if (row.getString("image_source") != null) {
            product.setImageSource(row.getString("image_source"));
        }
        return product.build();
    }
}
