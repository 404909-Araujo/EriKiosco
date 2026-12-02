package org.example.erikiosco.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Resuelve la clave con la que se firman los tokens.
 *
 * <p>Si {@code JWT_SECRET} (o {@code erikiosco.jwt.secret}) está definido, se usa ese. Si no, la primera
 * vez genera 32 bytes al azar y los guarda en {@code logs/jwt-secret.txt} (configurable con
 * {@code JWT_SECRET_ARCHIVO}). Así el sistema arranca sin editar archivos, pero las sesiones siguen
 * valiendo después de reiniciar. El archivo tiene la misma protección que la base: no se versiona.
 */
@Slf4j
@Component
public class SecretoJwt {

    private static final int BYTES = 32;
    private static final String ALGORITMO = "HmacSHA256";

    private final JwtProperties props;
    private final Path archivo;
    private volatile SecretKey clave;

    public SecretoJwt(JwtProperties props,
                      @Value("${erikiosco.jwt.archivo:logs/jwt-secret.txt}") String archivo) {
        this.props = props;
        this.archivo = Path.of(archivo);
    }

    /** La clave lista para firmar o validar. Se resuelve una sola vez por arranque. */
    public SecretKey clave() {
        SecretKey actual = clave;
        if (actual == null) {
            synchronized (this) {
                actual = clave;
                if (actual == null) {
                    actual = resolver();
                    clave = actual;
                }
            }
        }
        return actual;
    }

    private SecretKey resolver() {
        String configurada = props.secret();
        if (configurada != null && !configurada.isBlank()) {
            return desdeBase64(configurada.trim(), "erikiosco.jwt.secret / JWT_SECRET");
        }
        String guardada = leer();
        if (guardada == null) {
            guardada = generar();
        }
        return desdeBase64(guardada, archivo.toString());
    }

    private String leer() {
        try {
            if (!Files.exists(archivo)) {
                return null;
            }
            String texto = Files.readString(archivo, StandardCharsets.UTF_8).trim();
            return texto.isEmpty() ? null : texto;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la clave JWT de " + archivo + ": " + e.getMessage(), e);
        }
    }

    private String generar() {
        byte[] bytes = new byte[BYTES];
        new SecureRandom().nextBytes(bytes);
        String texto = Base64.getEncoder().encodeToString(bytes);
        try {
            Path carpeta = archivo.toAbsolutePath().getParent();
            if (carpeta != null) {
                Files.createDirectories(carpeta);
            }
            Files.writeString(archivo, texto, StandardCharsets.UTF_8);
            limitarPermisos();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la clave JWT en " + archivo + ": " + e.getMessage(), e);
        }
        log.warn("No se definió JWT_SECRET: se generó una clave en {}. Si se borra, se cierran todas las sesiones.",
                archivo.toAbsolutePath());
        return texto;
    }

    /** En Linux/Mac deja el archivo legible solo por el dueño. En Windows no aplica. */
    private void limitarPermisos() {
        try {
            Files.setPosixFilePermissions(archivo, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException | IOException e) {
            // Windows no soporta permisos POSIX; el archivo queda en la carpeta del sistema.
        }
    }

    private static SecretKey desdeBase64(String texto, String origen) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(texto);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("La clave JWT de " + origen + " no es Base64 válido", e);
        }
        if (bytes.length < BYTES) {
            throw new IllegalStateException("La clave JWT de " + origen + " debe tener al menos " + BYTES + " bytes (en Base64)");
        }
        return new SecretKeySpec(bytes, ALGORITMO);
    }
}
