package org.example.erikiosco.services;

import org.example.erikiosco.DTO.ActualizacionPreciosDto;
import org.example.erikiosco.DTO.AplicarPreciosDto;
import org.example.erikiosco.DTO.PrecioNuevoDto;

import java.util.List;

public interface ActualizacionPreciosService {
    /** Calcula los precios nuevos sin guardar nada. */
    List<PrecioNuevoDto> vistaPrevia(ActualizacionPreciosDto pedido);

    /** Aplica el porcentaje a los productos elegidos y devuelve cómo quedaron. */
    List<PrecioNuevoDto> aplicar(AplicarPreciosDto pedido);
}
