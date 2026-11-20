package org.example.erikiosco.DTO;

import java.util.List;

/** Qué pasa (o pasó) con cada fila de una importación de productos. */
public record ResultadoImportacionDto(
        int altas,
        int actualizaciones,
        int conErrores,
        boolean aplicado,
        List<FilaResultado> filas) {

    public enum Accion { ALTA, ACTUALIZACION, ERROR }

    public record FilaResultado(int numero, Accion accion, Long productoId, String nombre, List<String> errores) {
    }
}
