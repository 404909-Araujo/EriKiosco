package org.example.erikiosco.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.example.erikiosco.security.ErroresDeSeguridad;
import org.example.erikiosco.security.JwtProperties;
import org.example.erikiosco.security.RecuperacionProperties;
import org.example.erikiosco.security.TokenService;
import org.example.erikiosco.security.WhatsappProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.List;

/**
 * Quién puede hacer qué:
 * <ul>
 *   <li>Sin token: login, la página de inicio y la documentación (Swagger).</li>
 *   <li>Cualquier usuario logueado: consultar productos, promociones y proveedores, registrar y consultar
 *       ventas y compras, abrir/cerrar la caja y ver la actual, ver su perfil y cambiar su contraseña.</li>
 *   <li>Solo ADMIN: gestionar usuarios, productos, promociones y proveedores, anular ventas o compras,
 *       ver el historial de cajas y los reportes.</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, RecuperacionProperties.class, WhatsappProperties.class})
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, ErroresDeSeguridad errores) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API sin cookies: el token va en el header
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/usuarios/login").permitAll()
                        // recuperación de contraseña sin sesión (código de un solo uso y clave maestra)
                        .requestMatchers(HttpMethod.POST, "/usuarios/recuperacion", "/usuarios/recuperacion/admin").permitAll()
                        .requestMatchers("/", "/error", "/estado", "/estado/version", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // la aplicación web (Angular) cuando la sirve el mismo backend
                        .requestMatchers(HttpMethod.GET, "/index.html", "/*.js", "/*.css", "/*.ico", "/media/**",
                                "/icons/**", "/manifest.webmanifest", "/ngsw.json").permitAll()
                        .requestMatchers("/usuarios/me", "/usuarios/me/**").authenticated()
                        .requestMatchers("/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/ventas/*/anular", "/compras/*/anular").hasRole("ADMIN")
                        .requestMatchers("/ventas/**", "/compras/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/caja/actual").authenticated()
                        .requestMatchers(HttpMethod.GET, "/caja", "/caja/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/caja/*/arqueo").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/caja/movimientos/*/anular").hasRole("ADMIN")
                        .requestMatchers("/caja/**").authenticated()
                        .requestMatchers("/reportes/**", "/auditoria/**", "/backups/**", "/diagnostico").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/productos/**", "/proveedores/**", "/promociones/**").authenticated()
                        .requestMatchers("/productos/**", "/proveedores/**", "/promociones/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(errores))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(errores)
                        .accessDeniedHandler(errores));
        return http.build();
    }

    @Bean
    public JwtEncoder jwtEncoder(JwtProperties props) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(clave(props)));
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtProperties props) {
        return NimbusJwtDecoder.withSecretKey(clave(props)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** El rol del token ("rol": "ADMIN") se convierte en la autoridad ROLE_ADMIN. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(TokenService.CLAIM_ROL);
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${erikiosco.cors.origenes}") List<String> origenes) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origenes);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private static SecretKey clave(JwtProperties props) {
        if (props.secret() == null || props.secret().isBlank()) {
            throw new IllegalStateException("Falta erikiosco.jwt.secret: definí JWT_SECRET o ponelo en application-local.properties");
        }
        byte[] bytes = Base64.getDecoder().decode(props.secret());
        if (bytes.length < 32) {
            throw new IllegalStateException("erikiosco.jwt.secret debe tener al menos 32 bytes (en Base64)");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
