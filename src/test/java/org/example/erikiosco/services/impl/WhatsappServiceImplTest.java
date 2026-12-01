package org.example.erikiosco.services.impl;

import org.example.erikiosco.security.WhatsappProperties;
import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.services.WhatsappService;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * El envío real sale a internet, así que acá se prueba la parte que no depende de la red:
 * cuándo está habilitado y cómo se normaliza el número.
 */
class WhatsappServiceImplTest {

    private final AuditoriaService auditoria = mock(AuditoriaService.class);

    @Test
    void sinTelefonoNiApikey_quedaDeshabilitadoYNoIntentaEnviar() {
        WhatsappServiceImpl servicio =
                new WhatsappServiceImpl(new WhatsappProperties("", "", Duration.ofSeconds(1)), auditoria);

        WhatsappService.Resultado resultado =
                servicio.enviarCodigo(1L, "Azul", "AAAAA-AAAAA", LocalDateTime.now().plusHours(24));

        assertEquals(WhatsappService.Resultado.NO_CONFIGURADO, resultado);
    }

    @Test
    void conTelefonoYApikey_quedaHabilitado() {
        WhatsappProperties props = new WhatsappProperties("+54 9 11 2345-6789", "123456", null);

        assertTrue(props.habilitado());
        assertEquals("+5491123456789", props.telefonoNormalizado());
        assertEquals(Duration.ofSeconds(5), props.timeoutEfectivo());
    }

    @Test
    void soloConTelefono_noAlcanzaParaEnviar() {
        WhatsappProperties props = new WhatsappProperties("+5491123456789", "  ", null);

        assertFalse(props.habilitado());
    }
}
