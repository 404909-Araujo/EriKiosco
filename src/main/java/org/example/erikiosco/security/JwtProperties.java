package org.example.erikiosco.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuración de los tokens (prefijo {@code erikiosco.jwt}).
 *
 * @param secret     clave HMAC en Base64, de al menos 32 bytes. Nunca se versiona: va en
 *                   application-local.properties o en la variable de entorno JWT_SECRET.
 *                   Si queda vacía, se genera sola y se guarda en {@code erikiosco.jwt.archivo}.
 * @param expiracion cuánto dura un token desde el login (ej: 12h).
 */
@ConfigurationProperties("erikiosco.jwt")
public record JwtProperties(String secret, Duration expiracion) {
}
