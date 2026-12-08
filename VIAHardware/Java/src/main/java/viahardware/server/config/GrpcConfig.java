package viahardware.server.config;

import io.grpc.Status;
import io.grpc.StatusException;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.grpc.server.exception.GrpcExceptionHandler;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import viahardware.server.exception.BusinessRuleException;
import viahardware.server.exception.NotFoundException;

// Objects that Spring creates once and gives to every class that asks for them.
@Configuration
public class GrpcConfig {

    private static final Logger log = LoggerFactory.getLogger(GrpcConfig.class);

    // One place that turns our exceptions into gRPC status codes, which the Web API
    // turns into HTTP codes. The gRPC services just throw; Spring calls this for them.
    @Bean
    GrpcExceptionHandler grpcExceptionHandler() {
        return exception -> {
            if (exception instanceof StatusRuntimeException e) {
                return e.getStatus().asException(); // a status the service chose itself, e.g. wrong login
            }
            if (exception instanceof IllegalArgumentException) {
                return error(Status.INVALID_ARGUMENT, exception.getMessage());       // 400
            }
            if (exception instanceof NotFoundException) {
                return error(Status.NOT_FOUND, exception.getMessage());              // 404
            }
            if (exception instanceof BusinessRuleException) {
                return error(Status.FAILED_PRECONDITION, exception.getMessage());    // 409
            }
            if (exception instanceof DataAccessException) {
                // the real SQL error is logged here; C# only gets a short message
                log.error("Database error", exception);
                return error(Status.INTERNAL, "Database error");                     // 500
            }
            log.error("Unexpected error", exception);
            return error(Status.INTERNAL, exception.getMessage());                   // 500
        };
    }

    // BCrypt for register and login. Hashes made before (by jbcrypt, "$2a$...") still match.
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static StatusException error(Status status, String message) {
        return status.withDescription(message).asException();
    }
}
