package org.example.erikiosco.services;

import org.example.erikiosco.DTO.AuditoriaDto;

import java.time.LocalDate;
import java.util.List;

public interface AuditoriaService {
    /**
     * Registra una acción hecha por el usuario logueado, dentro de la transacción en curso
     * (si la acción falla y se deshace, el registro también).
     */
    void registrar(String accion, String entidad, Long idEntidad, String detalle);

    /** Lo registrado entre dos fechas (inclusive), lo más nuevo primero; como mucho 500 filas. */
    List<AuditoriaDto> buscar(LocalDate desde, LocalDate hasta);
}
