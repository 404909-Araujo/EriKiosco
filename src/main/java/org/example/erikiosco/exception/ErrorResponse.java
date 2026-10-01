package org.example.erikiosco.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/** Formato único de error que devuelve la API. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String mensaje,
        Map<String, String> errores // solo en errores de validación: campo → motivo
) {
    public static ErrorResponse of(int status, String mensaje) {
        return new ErrorResponse(LocalDateTime.now(), status, mensaje, null);
    }
}
