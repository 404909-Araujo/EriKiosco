package org.example.erikiosco.services.impl;

import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.DTO.CodigoRecuperacionDto;
import org.example.erikiosco.DTO.RecuperacionAdminDto;
import org.example.erikiosco.DTO.RecuperacionDto;
import org.example.erikiosco.DTO.UsuarioLoginDto;
import org.example.erikiosco.entity.Rol;
import org.example.erikiosco.entity.UsuariosEntity;
import org.example.erikiosco.security.RecuperacionProperties;
import org.example.erikiosco.security.TokenService;
import org.example.erikiosco.exception.BusinessException;
import org.example.erikiosco.exception.UnauthorizedException;
import org.example.erikiosco.mappers.UsuariosMapper;
import org.example.erikiosco.repository.UsuariosRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuariosServiceImplTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // costo bajo para que el test sea rápido
    private UsuariosRepository repo;
    private UsuariosServiceImpl service;
    private UsuariosEntity usuario;

    @BeforeEach
    void setUp() {
        repo = mock(UsuariosRepository.class);
        TokenService tokens = mock(TokenService.class);
        when(tokens.generar(any())).thenReturn(new TokenService.Token("token-de-prueba", Instant.now()));
        service = new UsuariosServiceImpl(repo, new UsuariosMapper(), encoder, tokens, mock(AuditoriaService.class),
                new RecuperacionProperties("clave-maestra"));

        usuario = new UsuariosEntity();
        usuario.setId(1L);
        usuario.setNombre("eri");
        usuario.setRol(Rol.ADMIN);
        usuario.setActivo(true);
        when(repo.findByNombre("eri")).thenReturn(Optional.of(usuario));
        when(repo.findById(1L)).thenReturn(Optional.of(usuario));
    }

    @Test
    void login_conHashBcrypt() {
        usuario.setContrasena(encoder.encode("secreta1"));

        assertEquals(1L, service.login(login("eri", "secreta1")).getId());
        assertThrows(UnauthorizedException.class, () -> service.login(login("eri", "otra")));
    }

    @Test
    void login_conContrasenaViejaEnTextoPlano_laMigraABcrypt() {
        usuario.setContrasena("secreta1");

        service.login(login("eri", "secreta1"));

        assertNotEquals("secreta1", usuario.getContrasena());
        assertTrue(encoder.matches("secreta1", usuario.getContrasena()));
    }

    @Test
    void login_usuarioInexistenteYContrasenaMala_mismoMensaje() {
        usuario.setContrasena(encoder.encode("secreta1"));
        when(repo.findByNombre("nadie")).thenReturn(Optional.empty());

        String a = assertThrows(UnauthorizedException.class, () -> service.login(login("nadie", "x"))).getMessage();
        String b = assertThrows(UnauthorizedException.class, () -> service.login(login("eri", "x"))).getMessage();
        assertEquals(a, b);
    }

    @Test
    void generarCodigoRecuperacion_guardaElHashYDevuelveElCodigoUnaVez() {
        usuario.setContrasena(encoder.encode("secreta1"));

        CodigoRecuperacionDto dto = service.generarCodigoRecuperacion(1L);

        assertTrue(dto.getCodigo().matches("[A-Z2-9]{5}-[A-Z2-9]{5}"), dto.getCodigo());
        assertNotEquals(dto.getCodigo(), usuario.getCodigoRecuperacion());
        assertTrue(encoder.matches(dto.getCodigo(), usuario.getCodigoRecuperacion()));
        assertTrue(dto.getExpiraEn().isAfter(LocalDateTime.now()));
        assertEquals(0, usuario.getCodigoRecuperacionIntentos());
    }

    @Test
    void recuperarContrasena_conCodigoValido_cambiaLaContrasenaYLimpiaElCodigo() {
        String codigo = service.generarCodigoRecuperacion(1L).getCodigo();

        service.recuperarContrasena(recuperacion("eri", codigo, "nuevaClave1"));

        assertTrue(encoder.matches("nuevaClave1", usuario.getContrasena()));
        assertNull(usuario.getCodigoRecuperacion());
        assertNull(usuario.getCodigoRecuperacionExpira());
    }

    @Test
    void recuperarContrasena_conCodigoIncorrecto_sumaUnIntentoYNoCambiaNada() {
        usuario.setContrasena(encoder.encode("secreta1"));
        service.generarCodigoRecuperacion(1L);

        assertThrows(BusinessException.class,
                () -> service.recuperarContrasena(recuperacion("eri", "AAAAA-AAAAA", "nuevaClave1")));

        assertEquals(1, usuario.getCodigoRecuperacionIntentos());
        assertTrue(encoder.matches("secreta1", usuario.getContrasena()));
    }

    @Test
    void recuperarContrasena_conCodigoVencido_fallaYLoDescarta() {
        String codigo = service.generarCodigoRecuperacion(1L).getCodigo();
        usuario.setCodigoRecuperacionExpira(LocalDateTime.now().minusMinutes(1));

        assertThrows(BusinessException.class,
                () -> service.recuperarContrasena(recuperacion("eri", codigo, "nuevaClave1")));

        assertNull(usuario.getCodigoRecuperacion());
    }

    @Test
    void recuperarAdmin_conClaveMaestraCorrecta_reseteaLaContrasena() {
        usuario.setContrasena(encoder.encode("secreta1"));

        service.recuperarAdmin(recuperacionAdmin("eri", "clave-maestra", "nuevaClave1"));

        assertTrue(encoder.matches("nuevaClave1", usuario.getContrasena()));
    }

    @Test
    void recuperarAdmin_conClaveMaestraIncorrecta_falla() {
        usuario.setContrasena(encoder.encode("secreta1"));

        assertThrows(BusinessException.class,
                () -> service.recuperarAdmin(recuperacionAdmin("eri", "otra", "nuevaClave1")));

        assertTrue(encoder.matches("secreta1", usuario.getContrasena()));
    }

    @Test
    void requiereAdminInicial_soloConLaBaseVacia() {
        when(repo.count()).thenReturn(0L);
        assertTrue(service.requiereAdminInicial());

        when(repo.count()).thenReturn(2L);
        assertFalse(service.requiereAdminInicial());
    }

    @Test
    void crearAdminInicial_creaUnAdminYDevuelveLaSesion() {
        when(repo.count()).thenReturn(0L);
        when(repo.existsByNombre("duenio")).thenReturn(false);

        var sesion = service.crearAdminInicial(primerAdmin("  duenio  ", "claveSegura1"));

        assertEquals("duenio", sesion.getNombre());
        assertEquals(Rol.ADMIN, sesion.getRol());
        assertEquals("token-de-prueba", sesion.getToken());
        var guardado = org.mockito.ArgumentCaptor.forClass(UsuariosEntity.class);
        verify(repo).save(guardado.capture());
        assertEquals("duenio", guardado.getValue().getNombre());
        assertEquals(Rol.ADMIN, guardado.getValue().getRol());
        assertTrue(guardado.getValue().getActivo());
        assertTrue(encoder.matches("claveSegura1", guardado.getValue().getContrasena()));
    }

    @Test
    void crearAdminInicial_fallaSiYaHayUsuarios() {
        when(repo.count()).thenReturn(1L);

        assertThrows(BusinessException.class,
                () -> service.crearAdminInicial(primerAdmin("duenio", "claveSegura1")));
        verify(repo, never()).save(any());
    }

    @Test
    void crearAdminInicial_fallaSiElNombreYaExiste() {
        when(repo.count()).thenReturn(0L);
        when(repo.existsByNombre("duenio")).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> service.crearAdminInicial(primerAdmin("duenio", "claveSegura1")));
    }

    @Test
    void solicitarCuenta_creaUnCajeroInactivo() {
        when(repo.count()).thenReturn(2L);
        when(repo.existsByNombre("cajera")).thenReturn(false);
        when(repo.countByActivoFalse()).thenReturn(0L);

        String mensaje = service.solicitarCuenta(solicitud("  cajera  ", "claveSegura1"));

        assertTrue(mensaje.toLowerCase().contains("administrador"));
        var guardado = org.mockito.ArgumentCaptor.forClass(UsuariosEntity.class);
        verify(repo).save(guardado.capture());
        assertEquals("cajera", guardado.getValue().getNombre());
        assertEquals(Rol.CAJERO, guardado.getValue().getRol());
        assertFalse(guardado.getValue().getActivo());
        assertTrue(encoder.matches("claveSegura1", guardado.getValue().getContrasena()));
    }

    @Test
    void solicitarCuenta_fallaSiTodaviaNoHayAdministrador() {
        when(repo.count()).thenReturn(0L);

        assertThrows(BusinessException.class,
                () -> service.solicitarCuenta(solicitud("cajera", "claveSegura1")));
        verify(repo, never()).save(any());
    }

    @Test
    void solicitarCuenta_fallaSiElNombreYaExiste() {
        when(repo.count()).thenReturn(2L);
        when(repo.existsByNombre("cajera")).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> service.solicitarCuenta(solicitud("cajera", "claveSegura1")));
        verify(repo, never()).save(any());
    }

    @Test
    void solicitarCuenta_fallaSiHayDemasiadasPendientes() {
        when(repo.count()).thenReturn(2L);
        when(repo.existsByNombre("cajera")).thenReturn(false);
        when(repo.countByActivoFalse()).thenReturn(20L);

        assertThrows(BusinessException.class,
                () -> service.solicitarCuenta(solicitud("cajera", "claveSegura1")));
        verify(repo, never()).save(any());
    }

    private org.example.erikiosco.DTO.SolicitudCuentaDto solicitud(String nombre, String contrasena) {
        var dto = new org.example.erikiosco.DTO.SolicitudCuentaDto();
        dto.setNombre(nombre);
        dto.setContrasena(contrasena);
        return dto;
    }

    private org.example.erikiosco.DTO.PrimerAdminDto primerAdmin(String nombre, String contrasena) {
        var dto = new org.example.erikiosco.DTO.PrimerAdminDto();
        dto.setNombre(nombre);
        dto.setContrasena(contrasena);
        return dto;
    }

    private RecuperacionDto recuperacion(String nombre, String codigo, String nueva) {
        RecuperacionDto dto = new RecuperacionDto();
        dto.setNombre(nombre);
        dto.setCodigo(codigo);
        dto.setContrasenaNueva(nueva);
        return dto;
    }

    private RecuperacionAdminDto recuperacionAdmin(String nombre, String clave, String nueva) {
        RecuperacionAdminDto dto = new RecuperacionAdminDto();
        dto.setNombre(nombre);
        dto.setClave(clave);
        dto.setContrasenaNueva(nueva);
        return dto;
    }

    private UsuarioLoginDto login(String nombre, String contrasena) {
        UsuarioLoginDto dto = new UsuarioLoginDto();
        dto.setNombre(nombre);
        dto.setContrasena(contrasena);
        return dto;
    }
}
