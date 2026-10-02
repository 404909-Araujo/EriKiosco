package org.example.erikiosco.services.impl;

import org.example.erikiosco.DTO.AperturaCajaDto;
import org.example.erikiosco.DTO.CajaDto;
import org.example.erikiosco.DTO.CierreCajaDto;
import org.example.erikiosco.DTO.TotalPorMetodoDto;
import org.example.erikiosco.entity.CajaEntity;
import org.example.erikiosco.entity.MetodoPago;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.repository.CajaRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CajaServiceImplTest {

    private CajaRepository cajaRepository;
    private VentasRepository ventasRepository;
    private CajaServiceImpl service;
    private CajaEntity caja;

    @BeforeEach
    void setUp() {
        cajaRepository = mock(CajaRepository.class);
        ventasRepository = mock(VentasRepository.class);
        UsuariosRepository usuariosRepository = mock(UsuariosRepository.class);
        service = new CajaServiceImpl(cajaRepository, usuariosRepository, ventasRepository);

        UsuariosEntity cajera = new UsuariosEntity();
        cajera.setId(2L);
        cajera.setNombre("azul");
        when(usuariosRepository.findById(2L)).thenReturn(Optional.of(cajera));

        caja = new CajaEntity();
        caja.setId(7L);
        caja.setFechaApertura(LocalDateTime.now());
        caja.setUsuarioApertura(cajera);
        caja.setMontoInicial(new BigDecimal("10000.00"));
    }

    @Test
    void cerrar_calculaArqueoSoloConElEfectivo() {
        when(cajaRepository.findByFechaCierreIsNull()).thenReturn(Optional.of(caja));
        when(ventasRepository.totalesPorMetodoDeCaja(7L)).thenReturn(List.of(
                new TotalPorMetodoDto(MetodoPago.EFECTIVO, 3L, new BigDecimal("5000.00")),
                new TotalPorMetodoDto(MetodoPago.DEBITO, 2L, new BigDecimal("8000.00"))));

        CierreCajaDto cierre = new CierreCajaDto();
        cierre.setEfectivoContado(new BigDecimal("14800"));
        CajaDto cerrada = service.cerrar(cierre, 2L);

        assertFalse(cerrada.isAbierta());
        assertEquals(0, new BigDecimal("15000").compareTo(cerrada.getEfectivoEsperado())); // 10000 inicial + 5000 efectivo
        assertEquals(0, new BigDecimal("-200").compareTo(cerrada.getDiferencia()));        // faltan 200
        assertEquals(0, new BigDecimal("13000").compareTo(cerrada.getTotalVentas()));
        assertEquals(5L, cerrada.getCantidadVentas());
    }

    @Test
    void corregirArqueo_deCajaCerrada_recalculaLaDiferencia() {
        caja.setFechaCierre(LocalDateTime.now());
        caja.setEfectivoContado(new BigDecimal("0.00")); // se habían olvidado de cargarlo
        when(cajaRepository.findById(7L)).thenReturn(Optional.of(caja));
        when(ventasRepository.totalesPorMetodoDeCaja(7L)).thenReturn(List.of(
                new TotalPorMetodoDto(MetodoPago.EFECTIVO, 3L, new BigDecimal("5000.00"))));

        CierreCajaDto correccion = new CierreCajaDto();
        correccion.setEfectivoContado(new BigDecimal("15100"));
        correccion.setObservaciones("se contó al día siguiente");
        CajaDto corregida = service.corregirArqueo(7L, correccion);

        assertEquals(0, new BigDecimal("15000").compareTo(corregida.getEfectivoEsperado()));
        assertEquals(0, new BigDecimal("100").compareTo(corregida.getDiferencia())); // sobran 100
        assertEquals("se contó al día siguiente", corregida.getObservaciones());
    }

    @Test
    void corregirArqueo_deCajaAbierta_falla() {
        when(cajaRepository.findById(7L)).thenReturn(Optional.of(caja)); // sin fecha de cierre
        CierreCajaDto correccion = new CierreCajaDto();
        correccion.setEfectivoContado(BigDecimal.TEN);

        assertThrows(BusinessException.class, () -> service.corregirArqueo(7L, correccion));
    }

    @Test
    void abrir_conOtraCajaAbierta_falla() {
        when(cajaRepository.findByFechaCierreIsNull()).thenReturn(Optional.of(caja));
        AperturaCajaDto apertura = new AperturaCajaDto();
        apertura.setMontoInicial(BigDecimal.ZERO);

        assertThrows(BusinessException.class, () -> service.abrir(apertura, 2L));
        verify(cajaRepository, never()).saveAndFlush(any());
    }
}
