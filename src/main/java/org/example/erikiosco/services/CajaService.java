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
    /**
     * Corrige el arqueo de una caja ya cerrada (por ejemplo, si se cargó mal el efectivo contado
     * o faltaron las observaciones). La diferencia se vuelve a calcular.
     */
    CajaDto corregirArqueo(Long id, CierreCajaDto dto);
    List<CajaDto> findAll();
    CajaDto findById(Long id);
}
