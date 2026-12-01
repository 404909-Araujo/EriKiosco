package org.example.erikiosco.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Código de recuperación recién generado. Se muestra una sola vez: en la base queda hasheado.
 *
 * <p>{@code envioWhatsapp} cuenta qué pasó con el aviso por WhatsApp, para que la pantalla lo pueda
 * aclarar: {@code NO_CONFIGURADO}, {@code ENVIADO} o {@code FALLO}. El código se devuelve igual.
 */
@Data
public class CodigoRecuperacionDto {
    private String nombre;
    private String codigo;
    private LocalDateTime expiraEn;
    private String envioWhatsapp = "NO_CONFIGURADO";

    public CodigoRecuperacionDto(String nombre, String codigo, LocalDateTime expiraEn) {
        this.nombre = nombre;
        this.codigo = codigo;
        this.expiraEn = expiraEn;
    }
}
