package viahardware.server.database;

import viahardware.grpc.Product;

import java.util.List;
import java.util.Optional;

// What the gRPC service needs to read products. Same idea as OrderRepository.
public interface ProductRepository {

    // categoryId 0 = all products
    List<Product> findAll(int categoryId);

    Optional<Product> findById(int id);
}
