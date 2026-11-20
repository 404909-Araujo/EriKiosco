package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ImportacionProductosDto;
import org.example.erikiosco.DTO.ResultadoImportacionDto;

public interface ImportacionProductosService {
    /** Dice qué se haría con cada fila (alta, actualización o error) sin guardar nada. */
    ResultadoImportacionDto vistaPrevia(ImportacionProductosDto pedido);

    /** Importa todas las filas; si alguna tiene errores no importa ninguna. */
    ResultadoImportacionDto aplicar(ImportacionProductosDto pedido);
}
