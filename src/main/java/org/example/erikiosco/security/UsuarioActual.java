package org.example.erikiosco.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Lee los datos del usuario logueado a partir de su token. */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
