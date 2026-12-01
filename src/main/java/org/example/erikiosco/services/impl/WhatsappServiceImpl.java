package org.example.erikiosco.services.impl;

import lombok.extern.slf4j.Slf4j;
import org.example.erikiosco.security.WhatsappProperties;
import org.example.erikiosco.services.AuditoriaService;
import org.example.erikiosco.services.WhatsappService;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Envía el código de recuperación por WhatsApp usando CallMeBot (un servicio gratuito que manda un
 * mensaje a un número que previamente autorizó el bot).
 *
 * <p>Todo es best-effort: timeouts cortos, sin reintentos y nunca se propaga la excepción, porque el
 * código igual se muestra en pantalla y el ADMIN se lo puede dictar al usuario.
 */
@Slf4j
@Service
public class WhatsappServiceImpl implements WhatsappService {

    private static final String URL_CALLEMBOT = "https://api.callmebot.com/whatsapp.php";
    private static final DateTimeFormatter VENCE = DateTimeFormatter.ofPattern("dd/MM 'a las' HH:mm", new Locale("es", "AR"));

    private final WhatsappProperties propiedades;
    private final AuditoriaService auditoria;
    private final RestClient http;

    public WhatsappServiceImpl(WhatsappProperties propiedades, AuditoriaService auditoria) {
        this.propiedades = propiedades;
        this.auditoria = auditoria;

        Duration timeout = propiedades.timeoutEfectivo();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public Resultado enviarCodigo(Long idUsuario, String usuario, String codigo, LocalDateTime expira) {
        if (!propiedades.habilitado()) {
            return Resultado.NO_CONFIGURADO;
        }

        String texto = "EriKiosco - código de recuperación para " + usuario + ": " + codigo
                + " (vence el " + expira.format(VENCE) + "). No lo compartas.";
        Resultado resultado;
        try {
            String cuerpo = http.get()
                    .uri(UriComponentsBuilder.fromHttpUrl(URL_CALLEMBOT)
                            .queryParam("phone", propiedades.telefonoNormalizado())
                            .queryParam("text", texto)
                            .queryParam("apikey", propiedades.apikey())
                            .encode()
                            .build()
                            .toUri())
                    .retrieve()
                    .body(String.class);
            // CallMeBot contesta 200 incluso cuando rechaza la apikey: hay que mirar el texto.
            resultado = pareceError(cuerpo) ? Resultado.FALLO : Resultado.ENVIADO;
            if (resultado == Resultado.FALLO) {
                log.warn("WhatsApp rechazó el envío del código: {}", recortar(cuerpo));
            }
        } catch (RestClientException e) {
            log.warn("No se pudo enviar el código por WhatsApp: {}", e.getMessage());
            resultado = Resultado.FALLO;
        }

        auditar(idUsuario, usuario, resultado);
        return resultado;
    }

    /**
     * CallMeBot contesta una página HTML. Cuando rechaza el pedido suele decir "invalid",
     * "not authorized", "not registered" o "wrong"; si no aparece nada de eso, se toma como enviado.
     */
    private static boolean pareceError(String cuerpo) {
        if (cuerpo == null) {
            return false;
        }
        String t = cuerpo.toLowerCase(Locale.ROOT);
        return t.contains("invalid") || t.contains("not authorized")
                || t.contains("not registered") || t.contains("wrong");
    }

    /** El registro de auditoría es informativo: si falla, no tiene que romper la recuperación. */
    private void auditar(Long idUsuario, String usuario, Resultado resultado) {
        String detalle = switch (resultado) {
            case ENVIADO -> "Se envió por WhatsApp el código de recuperación de " + usuario;
            case FALLO -> "No se pudo enviar por WhatsApp el código de recuperación de " + usuario;
            case NO_CONFIGURADO -> "WhatsApp sin configurar: el código de " + usuario + " quedó solo en pantalla";
        };
        try {
            auditoria.registrar("ENVIAR_CODIGO_WHATSAPP", "Usuario", idUsuario, detalle);
        } catch (RuntimeException e) {
            log.warn("No se pudo auditar el envío por WhatsApp: {}", e.getMessage());
        }
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return "(sin respuesta)";
        }
        String limpio = texto.replaceAll("\\s+", " ").trim();
        return limpio.length() > 200 ? limpio.substring(0, 200) + "..." : limpio;
    }
}
