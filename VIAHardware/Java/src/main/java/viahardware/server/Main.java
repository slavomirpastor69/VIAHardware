package viahardware.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Starts the Java server with Spring Boot. Spring then:
//   1. reads application.properties (and your db.properties)
//   2. creates the connection pool to PostgreSQL
//   3. creates every @Repository, @GrpcService and @Bean once and passes them to each other (dependency injection)
//   4. runs DatabaseCheck, which stops the server if a table is missing
//   5. starts the gRPC server on port 9090 with all @GrpcService classes and the reflection service
// The C# Web API connects to that port, exactly like before.
@SpringBootApplication
public class Main {

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }
}
