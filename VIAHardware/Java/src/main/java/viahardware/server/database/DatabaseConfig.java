package viahardware.server.database;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

// Reads the database settings from db.properties (in src/main/resources).
// Environment variables win, so each group member can use their own password
// without editing files: DB_URL, DB_USER, DB_PASSWORD, DB_SCHEMA, GRPC_PORT.
public class DatabaseConfig {

    private final Properties props = new Properties();

    public DatabaseConfig() {
        try (InputStream in = getClass().getResourceAsStream("/db.example.properties")) {
            if (in != null) {
                props.load(in);
            } else {
                System.out.println("No db.properties found, using defaults / environment variables");
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not read db.properties", e);
        }
    }

    public String url() {
        return get("DB_URL", "db.url", "jdbc:postgresql://localhost:5432/postgres");
    }

    // The schema that holds our tables (schema.sql creates "viahardware")
    public String schema() {
        return get("DB_SCHEMA", "db.schema", "viahardware");
    }

    public String user() {
        return get("DB_USER", "db.user", "postgres");
    }

    public String password() {
        return get("DB_PASSWORD", "db.password", "325689");
    }

    public int grpcPort() {
        return Integer.parseInt(get("GRPC_PORT", "grpc.port", "9090"));
    }

    private String get(String envName, String propName, String fallback) {
        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env;
        }
        return props.getProperty(propName, fallback).trim();
    }
}
