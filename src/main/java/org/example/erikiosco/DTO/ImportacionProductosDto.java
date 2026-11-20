package org.example.erikiosco.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * Filas leídas de un archivo CSV (o Excel guardado como CSV). Los valores llegan como texto, tal como estaban
 * en la planilla, y el servidor los interpreta: así los errores se informan con el número de fila.
 */
@Data
public class ImportacionProductosDto {

    /** Proveedor para las filas que no traen la columna proveedor (opcional). */
    private Long idProveedorPorDefecto;

    @NotEmpty(message = "El archivo no tiene filas")
    @Size(max = 2000, message = "Se pueden importar hasta 2000 filas por vez")
    private List<@Valid Fila> filas;

    @Data
    public static class Fila {
        /** Número de fila en el archivo, para los mensajes (la 1 es el encabezado). */
        private int numero;
        @Size(max = 50)
        private String codigoBarras;
        @Size(max = 60)
        private String nombre;
        @Size(max = 60)
        private String categoria;
        private String precio;
        private String costo;
        private String stockActual;
        private String stockMinimo;
        @Size(max = 60)
        private String proveedor;
    }
}
