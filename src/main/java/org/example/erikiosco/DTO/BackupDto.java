package org.example.erikiosco.DTO;

import java.time.LocalDateTime;

/** Un backup de la base: cuándo terminó, dónde quedó el archivo (en la PC del SQL Server) y cuánto pesa. */
public record BackupDto(LocalDateTime fecha, String archivo, long tamanoBytes, String nombre) {
}
