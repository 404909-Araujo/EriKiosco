package org.example.erikiosco.services.impl;

import org.springframework.data.domain.PageRequest;
import org.example.erikiosco.DTO.PaginaDto;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.AperturaCajaDto;
import org.example.erikiosco.DTO.CajaDto;
import org.example.erikiosco.DTO.CierreCajaDto;
import org.example.erikiosco.DTO.MovimientoCajaDto;
import org.example.erikiosco.DTO.MovimientoCajaRequestDto;
import org.example.erikiosco.DTO.TotalPorMetodoDto;
import org.example.erikiosco.entity.CajaEntity;
import org.example.erikiosco.entity.MetodoPago;
import org.example.erikiosco.entity.MovimientoCajaEntity;
import org.example.erikiosco.entity.TipoMovimiento;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.NotFoundException;
import org.example.erikiosco.repository.CajaRepository;
import org.example.erikiosco.repository.ComprasRepository;
import org.example.erikiosco.repository.MovimientosCajaRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.repository.VentasRepository;
import org.example.erikiosco.services.CajaService;
import org.example.erikiosco.util.Montos;
import org.springframework.dao.DataIntegrityViolationException;
import org.example.erikiosco.services.AuditoriaService;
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
    private final MovimientosCajaRepository movimientosRepository;
    private final ComprasRepository comprasRepository;
    private final AuditoriaService auditoria;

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
        BigDecimal esperado = efectivoEsperado(caja);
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
        BigDecimal esperado = efectivoEsperado(caja);
        BigDecimal contado = dto.getEfectivoContado().setScale(2, RoundingMode.HALF_UP);
        auditoria.registrar("CORREGIR_ARQUEO", "Caja", caja.getId(),
                "Contado: " + (caja.getEfectivoContado() == null ? "-" : Montos.formatear(caja.getEfectivoContado()))
                        + " -> " + Montos.formatear(contado)
                        + ". Observaciones: \"" + texto(caja.getObservaciones()) + "\" -> \"" + texto(dto.getObservaciones()) + "\"");

        caja.setEfectivoEsperado(esperado);
        caja.setEfectivoContado(contado);
        caja.setDiferencia(contado.subtract(esperado));
        caja.setObservaciones(dto.getObservaciones());
        return toDTO(caja);
    }

    @Override
    @Transactional
    public MovimientoCajaDto registrarMovimiento(MovimientoCajaRequestDto dto, Long usuarioId) {
        MovimientoCajaEntity m = nuevoMovimiento(dto.getTipo(), dto.getMonto(), dto.getMotivo(), buscarUsuario(usuarioId));
        return toDTO(m);
    }

    @Override
    @Transactional
    public MovimientoCajaEntity egresoPorCompra(BigDecimal monto, String motivo, UsuariosEntity usuario) {
        if (cajaRepository.findByFechaCierreIsNull().isEmpty()) {
            throw new BusinessException("No hay una caja abierta: la compra no se puede pagar con su efectivo");
        }
        return nuevoMovimiento(TipoMovimiento.EGRESO, monto, motivo, usuario);
    }

    @Override
    @Transactional
    public MovimientoCajaDto anularMovimiento(Long id) {
        MovimientoCajaEntity m = movimientosRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el movimiento " + id));
        if (!m.getActivo()) {
            throw new BusinessException("El movimiento " + id + " ya está anulado");
        }
        if (!m.getCaja().estaAbierta()) {
            throw new BusinessException("La caja de ese movimiento ya está cerrada");
        }
        comprasRepository.findByMovimientoCaja_Id(id).ifPresent(c -> {
            throw new BusinessException("Ese egreso es el pago de la compra #" + c.getId() + ": anulá la compra");
        });
        // anular un ingreso saca plata: no puede dejar el efectivo en negativo
        if (m.getTipo() == TipoMovimiento.INGRESO && efectivoEsperado(m.getCaja()).compareTo(m.getMonto()) < 0) {
            throw new BusinessException("No se puede anular: el efectivo de la caja quedaría en negativo");
        }
        m.setActivo(false);
        auditoria.registrar("ANULAR_MOVIMIENTO", "MovimientoCaja", m.getId(),
                (m.getTipo() == TipoMovimiento.EGRESO ? "Egreso" : "Ingreso") + " de " + Montos.formatear(m.getMonto()) + ": " + m.getMotivo());
        return toDTO(m);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaDto<CajaDto> historial(int pagina, int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > 100) {
            throw new BusinessException("La página empieza en 0 y el tamaño va de 1 a 100");
        }
        return PaginaDto.de(
                cajaRepository.findAllByOrderByFechaAperturaDescIdDesc(PageRequest.of(pagina, tamano)),
                this::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public CajaDto findById(Long id) {
        return toDTO(cajaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe la caja " + id)));
    }

    private MovimientoCajaEntity nuevoMovimiento(TipoMovimiento tipo, BigDecimal monto, String motivo, UsuariosEntity usuario) {
        CajaEntity caja = buscarAbierta();
        BigDecimal importe = monto.setScale(2, RoundingMode.HALF_UP);
        if (tipo == TipoMovimiento.EGRESO) {
            BigDecimal disponible = efectivoEsperado(caja);
            if (importe.compareTo(disponible) > 0) {
                throw new BusinessException("En la caja hay " + Montos.formatear(disponible)
                        + " en efectivo: no alcanza para sacar " + Montos.formatear(importe));
            }
        }
        MovimientoCajaEntity m = new MovimientoCajaEntity();
        m.setCaja(caja);
        m.setFecha(LocalDateTime.now());
        m.setTipo(tipo);
        m.setMonto(importe);
        m.setMotivo(motivo.trim());
        m.setUsuario(usuario);
        m.setActivo(true);
        return movimientosRepository.save(m);
    }

    private CajaDto toDTO(CajaEntity caja) {
        List<TotalPorMetodoDto> porMetodo = caja.getId() == null ? List.of()
                : ventasRepository.totalesPorMetodoDeCaja(caja.getId());
        List<MovimientoCajaEntity> movimientos = caja.getId() == null ? List.of()
                : movimientosRepository.deLaCaja(caja.getId());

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
        dto.setMovimientos(movimientos.stream().map(CajaServiceImpl::toDTO).toList());
        dto.setTotalIngresos(total(movimientos, TipoMovimiento.INGRESO));
        dto.setTotalEgresos(total(movimientos, TipoMovimiento.EGRESO));
        // abierta: se calcula en vivo; cerrada: lo que quedó registrado al cerrar
        dto.setEfectivoEsperado(caja.estaAbierta() ? efectivoEsperado(caja, porMetodo, movimientos) : caja.getEfectivoEsperado());
        dto.setEfectivoContado(caja.getEfectivoContado());
        dto.setDiferencia(caja.getDiferencia());
        dto.setObservaciones(caja.getObservaciones());
        return dto;
    }

    private static MovimientoCajaDto toDTO(MovimientoCajaEntity m) {
        return new MovimientoCajaDto(m.getId(), m.getCaja().getId(), m.getFecha(), m.getTipo(), m.getMonto(),
                m.getMotivo(), m.getUsuario().getNombre(), m.getActivo());
    }

    private BigDecimal efectivoEsperado(CajaEntity caja) {
        return efectivoEsperado(caja, ventasRepository.totalesPorMetodoDeCaja(caja.getId()),
                movimientosRepository.deLaCaja(caja.getId()));
    }

    /** Monto inicial + ventas en efectivo + ingresos - egresos (sin contar lo anulado). */
    static BigDecimal efectivoEsperado(CajaEntity caja, List<TotalPorMetodoDto> porMetodo, List<MovimientoCajaEntity> movimientos) {
        BigDecimal ventasEfectivo = porMetodo.stream()
                .filter(t -> t.metodoPago() == MetodoPago.EFECTIVO)
                .map(TotalPorMetodoDto::total)
                .findFirst().orElse(BigDecimal.ZERO);
        BigDecimal neto = movimientos.stream()
                .filter(MovimientoCajaEntity::getActivo)
                .map(MovimientoCajaEntity::importeConSigno)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return caja.getMontoInicial().add(ventasEfectivo).add(neto);
    }

    private static BigDecimal total(List<MovimientoCajaEntity> movimientos, TipoMovimiento tipo) {
        return movimientos.stream()
                .filter(m -> m.getActivo() && m.getTipo() == tipo)
                .map(MovimientoCajaEntity::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String texto(String s) {
        return s == null ? "" : s;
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
