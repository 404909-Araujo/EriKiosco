package org.example.erikiosco.services;

import org.example.erikiosco.DTO.AperturaCajaDto;
import org.example.erikiosco.DTO.CajaDto;
import org.example.erikiosco.DTO.CierreCajaDto;

import java.util.List;

public interface CajaService {
    /** Abre una caja nueva. Falla si ya hay una abierta. */
    CajaDto abrir(AperturaCajaDto dto, Long usuarioId);
    /** Estado de la caja abierta, con los totales hasta el momento. */
    CajaDto actual();
    /** Cierra la caja abierta y registra el arqueo (esperado vs. contado). */
    CajaDto cerrar(CierreCajaDto dto, Long usuarioId);
    List<CajaDto> findAll();
    CajaDto findById(Long id);
}
