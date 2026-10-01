package org.example.erikiosco.security;

import lombok.RequiredArgsConstructor;
import org.example.erikiosco.entity.UsuariosEntity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Emite los tokens JWT que devuelve el login. */
@Service
@RequiredArgsConstructor
public class TokenService {

    public static final String CLAIM_ROL = "rol";
    public static final String CLAIM_NOMBRE = "nombre";

    private final JwtEncoder encoder;
    private final JwtProperties props;

    public Token generar(UsuariosEntity usuario) {
        Instant ahora = Instant.now();
        Instant expira = ahora.plus(props.expiracion());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("erikiosco")
                .issuedAt(ahora)
                .expiresAt(expira)
                .subject(usuario.getId().toString())
                .claim(CLAIM_NOMBRE, usuario.getNombre())
                .claim(CLAIM_ROL, usuario.getRol().name())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String valor = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Token(valor, expira);
    }

    public record Token(String valor, Instant expiraEn) {
    }
}
