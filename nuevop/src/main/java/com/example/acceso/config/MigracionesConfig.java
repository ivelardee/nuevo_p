package com.example.acceso.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import java.nio.charset.StandardCharsets;
import java.io.InputStreamReader;
import java.util.*;

@Configuration
@ConditionalOnProperty(name="spring.flyway.enabled", havingValue="true", matchIfMissing=true)
public class MigracionesConfig {
    @Bean
    FlywayMigrationStrategy migraciones(@Value("${app.schema.adoptar-base-existente:false}") boolean adoptar) {
        return flyway -> {
            if (adoptar) {
                try (var connection = flyway.getConfiguration().getDataSource().getConnection()) {
                    var metadata = connection.getMetaData();
                    boolean historial;
                    try (var tables = metadata.getTables(connection.getCatalog(), null, "flyway_schema_history", null)) { historial = tables.next(); }
                    if (!historial) {
                        Properties esperado = new Properties();
                        try (var stream = getClass().getResourceAsStream("/db/baseline.properties")) {
                            if (stream == null) throw new IllegalStateException("Falta el manifiesto del esquema base.");
                            esperado.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
                        }
                        Map<String,String> actual = new HashMap<>();
                        try (var statement = connection.prepareStatement("SELECT TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE FROM information_schema.columns WHERE table_schema = DATABASE()"); var rs = statement.executeQuery()) {
                            while (rs.next()) actual.put(rs.getString(1)+"."+rs.getString(2), rs.getString(3)+"|"+rs.getString(4));
                        }
                        for (String columna : esperado.stringPropertyNames()) {
                            if (!esperado.getProperty(columna).equalsIgnoreCase(actual.getOrDefault(columna, "")))
                                throw new IllegalStateException("No se puede adoptar la base: revisa la columna " + columna + ". Restaura o migra el esquema previo antes de continuar.");
                        }
                        flyway.baseline();
                    }
                } catch (java.sql.SQLException | java.io.IOException ex) {
                    throw new IllegalStateException("No se pudo verificar el esquema existente.", ex);
                }
            }
            flyway.migrate();
        };
    }
}
