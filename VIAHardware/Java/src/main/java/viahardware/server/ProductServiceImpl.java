package viahardware.server;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import viahardware.grpc.CategoryList;
import viahardware.grpc.GetCategoriesRequest;
import viahardware.grpc.ProductServiceGrpc;
import viahardware.server.model.DAO.CategoryDAO;

import java.sql.SQLException;

// Implements ProductService from store.proto
public class ProductServiceImpl extends ProductServiceGrpc.ProductServiceImplBase {

    private final CategoryDAO categoryDAO = CategoryDAO.getInstance();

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
}
