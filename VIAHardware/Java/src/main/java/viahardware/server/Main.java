package viahardware.server;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionService;
import viahardware.server.database.DatabaseConfig;
import viahardware.server.database.DatabaseConnection;
import viahardware.server.database.OrderRepository;
import viahardware.server.database.PostgresOrderRepository;
import viahardware.server.database.PostgresProductRepository;
import viahardware.server.database.ProductRepository;

import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws Exception {
        DatabaseConfig config = new DatabaseConfig();

        // 1. Database: only checks the connection and that the tables exist (stops here with a clear error if not).
        //    It never runs schema.sql - run that by hand when you want a fresh database.
        DatabaseConnection database = DatabaseConnection.getInstance(config);

        database.checkConnection();

        OrderRepository orders = new PostgresOrderRepository(database);
        ProductRepository products = new PostgresProductRepository(database);

        // 2. gRPC server: the C# Web API connects to this port
        int port = config.grpcPort();
        Server server = ServerBuilder.forPort(port)
                .addService(new OrderServiceImpl(orders, products))
                .addService(new AuthServiceImpl())
                .addService(new ProductServiceImpl())
                .addService(ProtoReflectionService.newInstance()) // lets Postman / grpcurl list the methods
                .build()
                .start();

        System.out.println("Java gRPC server listening on port " + port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down gRPC server...");
            server.shutdown();
            try {
                if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                    server.shutdownNow();
                }
            } catch (InterruptedException e) {
                server.shutdownNow();
            }
        }));
        server.awaitTermination();


    }
}
