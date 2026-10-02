package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.AperturaCajaDto;
import org.example.erikiosco.DTO.CajaDto;
import org.example.erikiosco.DTO.CierreCajaDto;
import org.example.erikiosco.DTO.TotalPorMetodoDto;
import org.example.erikiosco.entity.CajaEntity;
import org.example.erikiosco.entity.MetodoPago;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.repository.CajaRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.example.erikiosco.services.CajaService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CajaServiceImpl implements CajaService {

    private final CajaRepository cajaRepository;
    private final UsuariosRepository usuariosRepository;
    private final VentasRepository ventasRepository;

    @Override
    @Transactional
    public CajaDto abrir(AperturaCajaDto dto, Long usuarioId) {
        if (cajaRepository.findByFechaCierreIsNull().isPresent()) {
            throw new BusinessException("Ya hay una caja abierta. Cerrala antes de abrir otra");
        }
        CajaEntity caja = new CajaEntity();
        caja.setFechaApertura(LocalDateTime.now());
        caja.setUsuarioApertura(buscarUsuario(usuarioId));
        caja.setMontoInicial(dto.getMontoInicial().setScale(2, RoundingMode.HALF_UP));
        try {
            // el índice único de la base impide dos cajas abiertas aunque dos pedidos lleguen a la vez
            cajaRepository.saveAndFlush(caja);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Ya hay una caja abierta. Cerrala antes de abrir otra");
        }
        return toDTO(caja);
    }

    @Override
    @Transactional(readOnly = true)
    public CajaDto actual() {
        return toDTO(buscarAbierta());
    }

    @Override
    @Transactional
    public CajaDto cerrar(CierreCajaDto dto, Long usuarioId) {
        CajaEntity caja = buscarAbierta();
        BigDecimal esperado = efectivoEsperado(caja, ventasRepository.totalesPorMetodoDeCaja(caja.getId()));
        BigDecimal contado = dto.getEfectivoContado().setScale(2, RoundingMode.HALF_UP);

        caja.setFechaCierre(LocalDateTime.now());
        caja.setUsuarioCierre(buscarUsuario(usuarioId));
        caja.setEfectivoEsperado(esperado);
        caja.setEfectivoContado(contado);
        caja.setDiferencia(contado.subtract(esperado));
        caja.setObservaciones(dto.getObservaciones());
        return toDTO(caja);
    }

    @Override
    @Transactional
    public CajaDto corregirArqueo(Long id, CierreCajaDto dto) {
        CajaEntity caja = cajaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe la caja " + id));
        if (caja.estaAbierta()) {
            throw new BusinessException("La caja " + id + " todavía está abierta: el arqueo se carga al cerrarla");
        }
        // el esperado se recalcula por si se anuló alguna venta de esa caja después del cierre
        BigDecimal esperado = efectivoEsperado(caja, ventasRepository.totalesPorMetodoDeCaja(caja.getId()));
        BigDecimal contado = dto.getEfectivoContado().setScale(2, RoundingMode.HALF_UP);

        caja.setEfectivoEsperado(esperado);
        caja.setEfectivoContado(contado);
        caja.setDiferencia(contado.subtract(esperado));
        caja.setObservaciones(dto.getObservaciones());
        return toDTO(caja);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CajaDto> findAll() {
        return cajaRepository.findAllByOrderByFechaAperturaDesc().stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CajaDto findById(Long id) {
        return toDTO(cajaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe la caja " + id)));
    }

    private CajaDto toDTO(CajaEntity caja) {
        List<TotalPorMetodoDto> porMetodo = caja.getId() == null ? List.of()
                : ventasRepository.totalesPorMetodoDeCaja(caja.getId());

        CajaDto dto = new CajaDto();
        dto.setId(caja.getId());
        dto.setAbierta(caja.estaAbierta());
        dto.setFechaApertura(caja.getFechaApertura());
        dto.setUsuarioApertura(caja.getUsuarioApertura().getNombre());
        dto.setMontoInicial(caja.getMontoInicial());
        dto.setFechaCierre(caja.getFechaCierre());
        dto.setUsuarioCierre(caja.getUsuarioCierre() == null ? null : caja.getUsuarioCierre().getNombre());
        dto.setVentasPorMetodo(porMetodo);
        dto.setCantidadVentas(porMetodo.stream().mapToLong(TotalPorMetodoDto::cantidad).sum());
        dto.setTotalVentas(porMetodo.stream().map(TotalPorMetodoDto::total).reduce(BigDecimal.ZERO, BigDecimal::add));
        // abierta: se calcula en vivo; cerrada: lo que quedó registrado al cerrar
        dto.setEfectivoEsperado(caja.estaAbierta() ? efectivoEsperado(caja, porMetodo) : caja.getEfectivoEsperado());
        dto.setEfectivoContado(caja.getEfectivoContado());
        dto.setDiferencia(caja.getDiferencia());
        dto.setObservaciones(caja.getObservaciones());
        return dto;
    }

    private static BigDecimal efectivoEsperado(CajaEntity caja, List<TotalPorMetodoDto> porMetodo) {
        BigDecimal ventasEfectivo = porMetodo.stream()
                .filter(t -> t.metodoPago() == MetodoPago.EFECTIVO)
                .map(TotalPorMetodoDto::total)
                .findFirst().orElse(BigDecimal.ZERO);
        return caja.getMontoInicial().add(ventasEfectivo);
    }

    private CajaEntity buscarAbierta() {
        return cajaRepository.findByFechaCierreIsNull()
                .orElseThrow(() -> new NotFoundException("No hay ninguna caja abierta"));
    }

    private UsuariosEntity buscarUsuario(Long id) {
        return usuariosRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el usuario " + id));
    }
}
