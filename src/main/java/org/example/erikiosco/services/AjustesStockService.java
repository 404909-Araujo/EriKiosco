package org.example.erikiosco.services;

import org.example.erikiosco.DTO.AjusteStockDto;
import org.example.erikiosco.DTO.AjusteStockRequestDto;

import java.time.LocalDate;
import java.util.List;

public interface AjustesStockService {
    /** Ajustes activos de un día. */
    List<AjusteStockDto> listar(LocalDate fecha);

    /** Descuenta stock sin tocar la caja y guarda el valor al costo. */
    AjusteStockDto crear(AjusteStockRequestDto request, Long usuarioId);

    /** Deshace un ajuste y devuelve la mercadería al stock. */
    AjusteStockDto anular(Long id);
}
