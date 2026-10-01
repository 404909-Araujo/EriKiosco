package org.example.erikiosco.integracion;

import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Antes de que arranque la aplicación borra todo el esquema y lo vuelve a crear con V1..Vn,
 * así cada corrida de tests parte de una base vacía (y se prueba que los scripts funcionan desde cero).
 */
@TestConfiguration(proxyBeanMethods = false)
public class BaseDeTestLimpia {

    @Bean
    FlywayMigrationStrategy limpiarYMigrar() {
        return flyway -> {
            // protección: nunca vaciar una base que no sea de test
            String base = nombreDeLaBase(flyway.getConfiguration().getDataSource());
            if (base == null || !base.toLowerCase().endsWith("_test")) {
                throw new IllegalStateException("Los tests de integración solo corren contra una base *_test, no contra: " + base);
            }
            flyway.clean();
            flyway.migrate();
        };
    }

    private static String nombreDeLaBase(DataSource dataSource) {
        try (Connection conexion = dataSource.getConnection()) {
            return conexion.getCatalog();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo conectar a la base de test", e);
        }
    }
}
