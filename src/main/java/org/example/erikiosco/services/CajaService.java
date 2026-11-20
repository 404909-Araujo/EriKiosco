package org.example.erikiosco.services;

import org.example.erikiosco.DTO.PaginaDto;
import org.example.erikiosco.DTO.AperturaCajaDto;
import org.example.erikiosco.DTO.CajaDto;
import org.example.erikiosco.DTO.CierreCajaDto;
import org.example.erikiosco.DTO.MovimientoCajaDto;
import org.example.erikiosco.DTO.MovimientoCajaRequestDto;
import org.example.erikiosco.entity.MovimientoCajaEntity;
import org.example.erikiosco.entity.UsuariosEntity;

import java.math.BigDecimal;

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
    /** Registra un ingreso o egreso de efectivo en la caja abierta. */
    MovimientoCajaDto registrarMovimiento(MovimientoCajaRequestDto dto, Long usuarioId);
    /** Anula un movimiento de la caja abierta (los de compras se anulan anulando la compra). */
    MovimientoCajaDto anularMovimiento(Long id);
    /** Egreso por una compra pagada con la caja; lo usa el servicio de compras dentro de su transacción. */
    MovimientoCajaEntity egresoPorCompra(BigDecimal monto, String motivo, UsuariosEntity usuario);
    /** Historial de cajas, de la más nueva a la más vieja. */
    PaginaDto<CajaDto> historial(int pagina, int tamano);
    CajaDto findById(Long id);
}
