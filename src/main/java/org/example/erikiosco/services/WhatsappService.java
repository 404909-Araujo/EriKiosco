package org.example.erikiosco.services;

import java.time.LocalDateTime;

/**
 * Manda por WhatsApp el código de recuperación que genera un ADMIN, para que le llegue al teléfono
 * del kiosco aunque el ADMIN no esté frente a la computadora.
 *
 * <p>Es un extra: el código siempre se muestra en pantalla, así que si no hay internet o el envío
 * falla, la recuperación funciona igual.
 */
public interface WhatsappService {

    enum Resultado {
        /** No hay número o apikey configurados: no se intentó enviar. */
        NO_CONFIGURADO,
        /** CallMeBot aceptó el mensaje. */
        ENVIADO,
        /** Se intentó y no se pudo (sin internet, servicio caído, apikey rechazada). */
        FALLO
    }

    /**
     * Intenta mandar el código. Nunca lanza: si algo sale mal devuelve {@link Resultado#FALLO} para
     * que el ADMIN igual vea el código en pantalla.
     */
    Resultado enviarCodigo(Long idUsuario, String usuario, String codigo, LocalDateTime expira);
}
