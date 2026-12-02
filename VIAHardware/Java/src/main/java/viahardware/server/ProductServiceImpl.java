package viahardware.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import viahardware.grpc.CategoryList;
import viahardware.grpc.GetCategoriesRequest;
import viahardware.grpc.GetProductRequest;
import viahardware.grpc.GetProductsRequest;
import viahardware.grpc.Product;
import viahardware.grpc.ProductList;
import viahardware.grpc.ProductServiceGrpc;
import viahardware.server.database.DataAccessException;
import viahardware.server.database.NotFoundException;
import viahardware.server.database.ProductRepository;
import viahardware.server.model.DAO.CategoryDAO;

import java.sql.SQLException;

// Implements ProductService from store.proto: categories and products, read only
public class ProductServiceImpl extends ProductServiceGrpc.ProductServiceImplBase {

    private final CategoryDAO categoryDAO = CategoryDAO.getInstance();
    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void getCategories(GetCategoriesRequest request, StreamObserver<CategoryList> responseObserver) {
        try {
            responseObserver.onNext(CategoryList.newBuilder()
                    .addAllCategories(categoryDAO.findAll())
                    .build());
            responseObserver.onCompleted();
        } catch (SQLException e) {
            System.err.println("Could not load categories: " + e.getMessage());
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Database error while loading categories")
                    .asRuntimeException());
        }
    }

    // category_id 0 = all products
    @Override
    public void getProducts(GetProductsRequest request, StreamObserver<ProductList> responseObserver) {
        try {
            responseObserver.onNext(ProductList.newBuilder()
                    .addAllProducts(productRepository.findAll(request.getCategoryId()))
                    .build());
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            sendError(responseObserver, e);
        }
    }

    @Override
    public void getProduct(GetProductRequest request, StreamObserver<Product> responseObserver) {
        try {
            Product product = productRepository.findById(request.getId())
                    .orElseThrow(() -> new NotFoundException("Product " + request.getId() + " does not exist"));
            responseObserver.onNext(product);
            responseObserver.onCompleted();
        } catch (RuntimeException e) {
            sendError(responseObserver, e);
        }
    }

    // Turns our exceptions into gRPC status codes, which the Web API turns into HTTP codes
    private static void sendError(StreamObserver<?> responseObserver, RuntimeException e) {
        Status status;
        if (e instanceof NotFoundException) {
            status = Status.NOT_FOUND;                // 404
        } else if (e instanceof DataAccessException) {
            // the real SQL error is printed here; C# only gets the short message
            System.err.println(e.getMessage() + ": " + (e.getCause() != null ? e.getCause().getMessage() : ""));
            status = Status.INTERNAL;                 // 500
        } else {
            e.printStackTrace();
            status = Status.INTERNAL;
        }
        responseObserver.onError(status.withDescription(e.getMessage()).asRuntimeException());
    }
}
