package viahardware.server;

import io.grpc.Server;
import io.grpc.ServerBuilder;

public class Main {
    public static void main(String[] args) throws Exception {
        int port = 9090;

        Server server = ServerBuilder.forPort(port)
                .addService(new OrderServiceImpl())
                .build()
                .start();

        System.out.println("Java gRPC server listening on port " + port);

        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown));
        server.awaitTermination();
    }
}
