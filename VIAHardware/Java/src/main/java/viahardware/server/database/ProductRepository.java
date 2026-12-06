package viahardware.server.database;

import viahardware.grpc.Category;
import viahardware.grpc.Product;

import java.util.List;
import java.util.Optional;

// What the gRPC service needs to read the product catalog. Same idea as OrderRepository.
public interface ProductRepository {

    // All rows of the category table (the tabs in the menu)
    List<Category> findCategories();

    // categoryId 0 = all products
    List<Product> findAll(int categoryId);

    Optional<Product> findById(int id);
}
