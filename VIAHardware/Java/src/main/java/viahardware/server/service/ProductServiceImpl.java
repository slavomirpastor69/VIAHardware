package viahardware.server.service;

import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;
import viahardware.grpc.CategoryList;
import viahardware.grpc.GetCategoriesRequest;
import viahardware.grpc.GetProductRequest;
import viahardware.grpc.GetProductsRequest;
import viahardware.grpc.Product;
import viahardware.grpc.ProductList;
import viahardware.grpc.ProductServiceGrpc;
import viahardware.server.exception.NotFoundException;
import viahardware.server.data.ProductRepository;

// Implements ProductService from store.proto: categories and products, read only.
// Errors are not caught here: GrpcConfig turns any exception into the right gRPC status.
@GrpcService
public class ProductServiceImpl extends ProductServiceGrpc.ProductServiceImplBase {

    private final ProductRepository products;

    public ProductServiceImpl(ProductRepository products) {
        this.products = products;
    }

    @Override
    public void getCategories(GetCategoriesRequest request, StreamObserver<CategoryList> responseObserver) {
        responseObserver.onNext(CategoryList.newBuilder()
                .addAllCategories(products.findCategories())
                .build());
        responseObserver.onCompleted();
    }

    // category_id 0 = all products
    @Override
    public void getProducts(GetProductsRequest request, StreamObserver<ProductList> responseObserver) {
        responseObserver.onNext(ProductList.newBuilder()
                .addAllProducts(products.findAll(request.getCategoryId()))
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void getProduct(GetProductRequest request, StreamObserver<Product> responseObserver) {
        Product product = products.findById(request.getId())
                .orElseThrow(() -> new NotFoundException("Product " + request.getId() + " does not exist"));
        responseObserver.onNext(product);
        responseObserver.onCompleted();
    }
}
