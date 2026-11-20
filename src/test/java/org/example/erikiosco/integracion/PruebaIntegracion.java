package org.example.erikiosco.integracion;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Levanta la aplicación completa (seguridad incluida) contra la base EriKiosco_test,
 * que se vacía y se recrea con los scripts de Flyway al iniciar. Ver {@link BaseDeTestLimpia}.
 * La URL se puede cambiar con la variable de entorno DB_URL_TEST.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
        "spring.datasource.url=${DB_URL_TEST:jdbc:sqlserver://localhost:1433;databaseName=EriKiosco_test;encrypt=false;trustServerCertificate=true}",
        "spring.flyway.clean-disabled=false",
        "spring.flyway.baseline-on-migrate=false",
        "spring.jpa.show-sql=false",
        "erikiosco.backup.automatico=false",
        "erikiosco.admin-inicial.nombre=" + PruebaIntegracion.ADMIN,
        "erikiosco.admin-inicial.contrasena=" + PruebaIntegracion.ADMIN_CONTRASENA,
        // clave solo para tests
        "erikiosco.jwt.secret=dGVzdC1zb2xhbWVudGUtcGFyYS1wcnVlYmFzLWRlLWludGVncmFjaW9uLWVyaWtpb3Njbw=="
})
@AutoConfigureMockMvc
@Import(BaseDeTestLimpia.class)
public @interface PruebaIntegracion {
    String ADMIN = "admin";
    String ADMIN_CONTRASENA = "admin-test-123";
}
