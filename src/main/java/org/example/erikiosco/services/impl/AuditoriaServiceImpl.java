package org.example.erikiosco.services.impl;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.DTO.AuditoriaDto;
import org.example.erikiosco.entity.AuditoriaEntity;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.repository.AuditoriaRepository;
import org.example.erikiosco.repository.UsuariosRepository;
import org.example.erikiosco.services.AuditoriaService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditoriaServiceImpl implements AuditoriaService {

    private static final int MAX_DETALLE = 500;

    private final AuditoriaRepository auditoriaRepository;
    private final UsuariosRepository usuariosRepository;

    @Override
    @Transactional
    public void registrar(String accion, String entidad, Long idEntidad, String detalle) {
        AuditoriaEntity a = new AuditoriaEntity();
        a.setFecha(LocalDateTime.now());
        Long usuarioId = usuarioLogueado();
        if (usuarioId != null) {
            a.setUsuario(usuariosRepository.getReferenceById(usuarioId));
        }
        a.setAccion(accion);
        a.setEntidad(entidad);
        a.setIdEntidad(idEntidad);
        a.setDetalle(detalle.length() > MAX_DETALLE ? detalle.substring(0, MAX_DETALLE - 3) + "..." : detalle);
        auditoriaRepository.save(a);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditoriaDto> buscar(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new BusinessException("'desde' no puede ser posterior a 'hasta'");
        }
        return auditoriaRepository.entre(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(), PageRequest.of(0, 500))
                .stream()
                .map(a -> new AuditoriaDto(a.getId(), a.getFecha(),
                        a.getUsuario() == null ? "Sistema" : a.getUsuario().getNombre(),
                        a.getAccion(), a.getEntidad(), a.getIdEntidad(), a.getDetalle()))
                .toList();
    }

    /** Id del usuario del token de la petición actual (null si no hay, por ejemplo al arrancar). */
    private static Long usuarioLogueado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            try {
                return Long.valueOf(jwt.getSubject());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
