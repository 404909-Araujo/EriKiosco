package org.example.erikiosco.controller;

import org.example.erikiosco.DTO.PaginaDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.AperturaCajaDto;
import org.example.erikiosco.DTO.CajaDto;
import org.example.erikiosco.DTO.CierreCajaDto;
import org.example.erikiosco.DTO.MovimientoCajaDto;
import org.example.erikiosco.DTO.MovimientoCajaRequestDto;
import org.example.erikiosco.security.UsuarioActual;
import org.example.erikiosco.services.CajaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/caja")
@RequiredArgsConstructor
public class CajaController {

    private final CajaService cajaService;

    @PostMapping("/abrir")
    @ResponseStatus(HttpStatus.CREATED)
    public CajaDto abrir(@Valid @RequestBody AperturaCajaDto dto, @AuthenticationPrincipal Jwt jwt) {
        return cajaService.abrir(dto, UsuarioActual.id(jwt));
    }

    /** Caja abierta con los totales hasta ahora (404 si no hay ninguna abierta). */
    @GetMapping("/actual")
    public CajaDto actual() {
        return cajaService.actual();
    }

    @PostMapping("/cerrar")
    public CajaDto cerrar(@Valid @RequestBody CierreCajaDto dto, @AuthenticationPrincipal Jwt jwt) {
        return cajaService.cerrar(dto, UsuarioActual.id(jwt));
    }

    /** Ingreso o egreso de efectivo en la caja abierta (pago a proveedor, retiro, cambio). */
    @PostMapping("/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoCajaDto registrarMovimiento(@Valid @RequestBody MovimientoCajaRequestDto dto, @AuthenticationPrincipal Jwt jwt) {
        return cajaService.registrarMovimiento(dto, UsuarioActual.id(jwt));
    }

    /** Anula un movimiento de la caja abierta (solo ADMIN). */
    @PatchMapping("/movimientos/{id}/anular")
    public MovimientoCajaDto anularMovimiento(@PathVariable Long id) {
        return cajaService.anularMovimiento(id);
    }

    /** Corrige el efectivo contado y las observaciones de una caja ya cerrada (solo ADMIN). */
    @PutMapping("/{id}/arqueo")
    public CajaDto corregirArqueo(@PathVariable Long id, @Valid @RequestBody CierreCajaDto dto) {
        return cajaService.corregirArqueo(id, dto);
    }

    /** Historial de cajas, paginado: /caja?pagina=0&tamano=20 (solo ADMIN). */
    @GetMapping
    public PaginaDto<CajaDto> historial(@RequestParam(defaultValue = "0") int pagina,
                                                                @RequestParam(defaultValue = "20") int tamano) {
        return cajaService.historial(pagina, tamano);
    }

    /** Detalle de una caja (solo ADMIN). */
    @GetMapping("/{id}")
    public CajaDto obtener(@PathVariable Long id) {
        return cajaService.findById(id);
    }
}
