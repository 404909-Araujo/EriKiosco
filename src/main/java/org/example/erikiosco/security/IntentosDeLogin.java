package org.example.erikiosco.security;

import org.example.erikiosco.exception.DemasiadosIntentosException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Freno contra quien prueba contraseñas: después de varios intentos fallidos seguidos, ese usuario (o esa
 * dirección IP) queda bloqueado un rato. Vive en memoria: alcanza para una sola instancia del servidor.
 */
@Component
public class IntentosDeLogin {

    static final int MAX_POR_USUARIO = 5;
    static final int MAX_POR_IP = 20;
    static final Duration VENTANA = Duration.ofMinutes(15);

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final Clock reloj;

    public IntentosDeLogin() {
        this(Clock.systemUTC());
    }

    IntentosDeLogin(Clock reloj) {
        this.reloj = reloj;
    }

    /** Falla con 429 si el usuario o la IP están bloqueados. Se llama antes de comprobar la contraseña. */
    public void verificar(String usuario, String ip) {
        Instant ahora = reloj.instant();
        for (String clave : new String[]{claveUsuario(usuario), "ip:" + ip}) {
            Registro r = registros.get(clave);
            if (r != null && r.bloqueadoHasta != null && ahora.isBefore(r.bloqueadoHasta)) {
                long minutos = Math.max(1, Duration.between(ahora, r.bloqueadoHasta).toMinutes() + 1);
                throw new DemasiadosIntentosException("Demasiados intentos fallidos. Probá de nuevo en " + minutos + " minutos.");
            }
        }
    }

    public void fallo(String usuario, String ip) {
        sumar(claveUsuario(usuario), MAX_POR_USUARIO);
        sumar("ip:" + ip, MAX_POR_IP);
        if (registros.size() > 10_000) {
            limpiarViejos();
        }
    }

    /** Un login correcto borra los fallos de ese usuario (no los de la IP). */
    public void exito(String usuario) {
        registros.remove(claveUsuario(usuario));
    }

    private void sumar(String clave, int maximo) {
        Instant ahora = reloj.instant();
        registros.compute(clave, (k, r) -> {
            if (r == null || r.desde.plus(VENTANA).isBefore(ahora)) {
                r = new Registro(ahora);
            }
            r.fallos++;
            if (r.fallos >= maximo) {
                r.bloqueadoHasta = ahora.plus(VENTANA);
                r.fallos = 0;
                r.desde = ahora;
            }
            return r;
        });
    }

    private void limpiarViejos() {
        Instant limite = reloj.instant().minus(VENTANA);
        registros.values().removeIf(r -> r.desde.isBefore(limite)
                && (r.bloqueadoHasta == null || r.bloqueadoHasta.isBefore(reloj.instant())));
    }

    private static String claveUsuario(String usuario) {
        return "u:" + (usuario == null ? "" : usuario.trim().toLowerCase(Locale.ROOT));
    }

    private static final class Registro {
        Instant desde;
        int fallos;
        Instant bloqueadoHasta;

        Registro(Instant desde) {
            this.desde = desde;
        }
    }
}
