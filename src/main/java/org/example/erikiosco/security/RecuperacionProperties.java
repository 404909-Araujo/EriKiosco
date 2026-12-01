package org.example.erikiosco.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Recuperación de contraseña (prefijo {@code erikiosco.recuperacion}).
 *
 * @param clave clave maestra que permite resetear la contraseña de un ADMIN cuando nadie puede
 *              entrar. Va en application-local.properties o en la variable RECUPERACION_CLAVE.
 *              Si queda vacía, esa vía queda deshabilitada.
 */
@ConfigurationProperties("erikiosco.recuperacion")
public record RecuperacionProperties(String clave) {
}
