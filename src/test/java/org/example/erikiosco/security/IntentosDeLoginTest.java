package org.example.erikiosco.security;

import org.example.erikiosco.exception.DemasiadosIntentosException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IntentosDeLoginTest {

    /** Reloj que se puede adelantar a mano. */
    static class RelojDePrueba extends Clock {
        Instant ahora = Instant.parse("2026-11-20T10:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    }

    private final RelojDePrueba reloj = new RelojDePrueba();
    private final IntentosDeLogin intentos = new IntentosDeLogin(reloj);

    @Test
    void despuesDeCincoFallosElUsuarioQuedaBloqueado_yDespuesSeLibera() {
        for (int i = 0; i < IntentosDeLogin.MAX_POR_USUARIO; i++) {
            intentos.verificar("Ana", "1.1.1.1");
            intentos.fallo("Ana", "1.1.1.1");
        }
        // bloqueado aunque cambie mayúsculas o venga de otra IP
        assertThatThrownBy(() -> intentos.verificar("ana", "2.2.2.2")).isInstanceOf(DemasiadosIntentosException.class);
        // otro usuario sigue pudiendo entrar
        assertThatCode(() -> intentos.verificar("Beto", "2.2.2.2")).doesNotThrowAnyException();

        reloj.ahora = reloj.ahora.plus(IntentosDeLogin.VENTANA).plusSeconds(1);
        assertThatCode(() -> intentos.verificar("Ana", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void unLoginCorrectoBorraLosFallos() {
        for (int i = 0; i < IntentosDeLogin.MAX_POR_USUARIO - 1; i++) intentos.fallo("Ana", "1.1.1.1");
        intentos.exito("Ana");
        intentos.fallo("Ana", "1.1.1.1");
        assertThatCode(() -> intentos.verificar("Ana", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void muchosFallosDesdeLaMismaIp_conDistintosUsuarios_bloqueanLaIp() {
        for (int i = 0; i < IntentosDeLogin.MAX_POR_IP; i++) intentos.fallo("usuario" + i, "9.9.9.9");
        assertThatThrownBy(() -> intentos.verificar("otro", "9.9.9.9")).isInstanceOf(DemasiadosIntentosException.class);
        assertThatCode(() -> intentos.verificar("otro", "8.8.8.8")).doesNotThrowAnyException();
    }

    @Test
    void losFallosViejosNoSeAcumulan() {
        for (int i = 0; i < IntentosDeLogin.MAX_POR_USUARIO - 1; i++) intentos.fallo("Ana", "1.1.1.1");
        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(20));
        intentos.fallo("Ana", "1.1.1.1");
        assertThatCode(() -> intentos.verificar("Ana", "1.1.1.1")).doesNotThrowAnyException();
    }
}
