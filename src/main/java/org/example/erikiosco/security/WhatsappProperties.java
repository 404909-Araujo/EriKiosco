package org.example.erikiosco.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Envío del código de recuperación por WhatsApp con CallMeBot (prefijo {@code erikiosco.whatsapp}).
 *
 * <p>Es opcional: si faltan el número o la apikey, no se intenta enviar nada y el código se sigue
 * mostrando en pantalla. Así la recuperación funciona igual si no hay internet.
 *
 * @param telefono número fijo del kiosco que recibe los códigos, con código de país
 *                 (por ejemplo {@code +5491123456789})
 * @param apikey   clave que da CallMeBot al número que recibe los mensajes
 * @param timeout  cuánto esperar como máximo al servicio, para no colgar la pantalla de Usuarios
 */
@ConfigurationProperties("erikiosco.whatsapp")
public record WhatsappProperties(String telefono, String apikey, Duration timeout) {

    /** Hay número y apikey: se puede intentar el envío. */
    public boolean habilitado() {
        return telefono != null && !telefono.isBlank() && apikey != null && !apikey.isBlank();
    }

    /** El número solo con dígitos y un "+" adelante, que es como lo pide CallMeBot. */
    public String telefonoNormalizado() {
        String soloDigitos = telefono == null ? "" : telefono.replaceAll("[^0-9]", "");
        return "+" + soloDigitos;
    }

    /** 5 segundos si no se configuró nada razonable. */
    public Duration timeoutEfectivo() {
        return timeout == null || timeout.isZero() || timeout.isNegative() ? Duration.ofSeconds(5) : timeout;
    }
}
