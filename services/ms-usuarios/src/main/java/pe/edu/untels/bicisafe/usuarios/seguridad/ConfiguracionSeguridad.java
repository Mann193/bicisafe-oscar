package pe.edu.untels.bicisafe.usuarios.seguridad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;
import pe.edu.untels.bicisafe.commons.seguridad.ClienteTokenServicio;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.commons.seguridad.RespuestasSeguridad;
import pe.edu.untels.bicisafe.commons.seguridad.Roles;
import pe.edu.untels.bicisafe.commons.seguridad.ValidadorRevocacion;
import pe.edu.untels.bicisafe.usuarios.repository.TokenRevocadoRepository;

/**
 * Seguridad de ms-usuarios: valida los JWT con su propia clave pública, aplica RBAC por
 * ruta y guarda las contraseñas con BCrypt (factor 10, RNF-03).
 */
@Configuration
@EnableWebSecurity
public class ConfiguracionSeguridad {

    private static final String[] PUBLICAS = {
            "/api/v1/auth/registro",
            "/api/v1/auth/verificar",
            "/api/v1/auth/login",
            "/api/v1/auth/logout",
            "/api/v1/auth/recuperar-password",
            "/api/v1/auth/restablecer-password",
            "/api/v1/auth/token-servicio",
            "/api/v1/auth/jwks",
            "/api/v1/auth/revocados",
            "/actuator/health/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/error"
    };

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, ConvertidorRoles convertidor) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLICAS).permitAll()
                        .requestMatchers(HttpMethod.POST, EventoDominio.RUTA_RECEPCION).hasRole(Roles.SERVICIO)
                        .requestMatchers("/api/v1/admin/**").hasRole(Roles.ADMIN)
                        .requestMatchers("/api/v1/usuarios/**").hasAnyRole(Roles.CICLISTA, Roles.ADMIN)
                        .anyRequest().denyAll())
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidor))
                        .authenticationEntryPoint(RespuestasSeguridad.noAutenticado())
                        .accessDeniedHandler(RespuestasSeguridad.accesoDenegado()))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(RespuestasSeguridad.noAutenticado())
                        .accessDeniedHandler(RespuestasSeguridad.accesoDenegado()));
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(ClavesFirma claves, @Value("${bicisafe.jwt.emisor:bicisafe-lima}") String emisor,
                                 TokenRevocadoRepository revocados) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(claves.publica()).build();
        // ms-usuarios consulta su propia tabla: un token cerrado deja de valer de inmediato aquí.
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(emisor),
                new ValidadorRevocacion(jti -> jti != null && revocados.existsById(jti))));
        return decoder;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public ClienteTokenServicio clienteTokenServicio(EmisorJwt emisor,
                                                     @Value("${spring.application.name}") String nombre) {
        return new TokenServicioLocal(emisor, nombre);
    }
}
