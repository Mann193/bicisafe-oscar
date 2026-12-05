package pe.edu.untels.bicisafe.gateway.config;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.server.ServerWebExchange;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;
import pe.edu.untels.bicisafe.commons.seguridad.ClavesRsa;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.commons.seguridad.ListaRevocacion;
import pe.edu.untels.bicisafe.commons.seguridad.PropiedadesJwt;
import pe.edu.untels.bicisafe.commons.seguridad.ValidadorRevocacion;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import pe.edu.untels.bicisafe.commons.seguridad.Roles;
import reactor.core.publisher.Mono;

/**
 * Primera validación del JWT en el borde (AD-02, AD-05): firma RS256, vigencia, emisor y
 * rol. Cada microservicio vuelve a validar el token (defensa en profundidad).
 */
@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties(PropiedadesJwt.class)
public class ConfiguracionSeguridad {

    @Bean
    public SecurityWebFilterChain cadenaSeguridad(ServerHttpSecurity http) {
        String[] usuariosAutenticados = {Roles.CICLISTA, Roles.ADMIN};
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .cors(cors -> { })
                .authorizeExchange(auth -> auth
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/actuator/health/**", "/actuator/health").permitAll()
                        .pathMatchers("/api/v1/auth/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/v1/rutas", "/api/v1/rutas/**").permitAll()
                        // Consulta interna entre servicios: no se expone por el gateway (Tabla 13).
                        .pathMatchers("/api/v1/incidentes/cercanos", "/eventos", "/eventos/**").denyAll()
                        .pathMatchers(HttpMethod.GET, "/api/v1/incidentes/mios").hasAnyRole(usuariosAutenticados)
                        .pathMatchers(HttpMethod.GET, "/api/v1/incidentes", "/api/v1/incidentes/**").permitAll()
                        .pathMatchers(HttpMethod.POST, "/api/v1/incidentes", "/api/v1/incidentes/**")
                        .hasAnyRole(usuariosAutenticados)
                        .pathMatchers("/api/v1/admin/**").hasRole(Roles.ADMIN)
                        .pathMatchers("/api/v1/usuarios/**", "/api/v1/rutas-guardadas", "/api/v1/rutas-guardadas/**")
                        .hasAnyRole(usuariosAutenticados)
                        .anyExchange().denyAll())
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                new ReactiveJwtAuthenticationConverterAdapter(new ConvertidorRoles())))
                        .authenticationEntryPoint((exchange, e) ->
                                escribir(exchange, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión para acceder a este recurso."))
                        .accessDeniedHandler((exchange, e) ->
                                escribir(exchange, HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta acción.")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((exchange, ex) ->
                                escribir(exchange, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión para acceder a este recurso."))
                        .accessDeniedHandler((exchange, ex) ->
                                escribir(exchange, HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta acción.")))
                .build();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder(PropiedadesJwt propiedades,
                                         org.springframework.beans.factory.ObjectProvider<ListaRevocacion> lista) {
        NimbusReactiveJwtDecoder decoder = propiedades.tieneClavePublica()
                ? NimbusReactiveJwtDecoder.withPublicKey(ClavesRsa.leerPublica(propiedades.clavePublica())).build()
                : NimbusReactiveJwtDecoder.withJwkSetUri(propiedades.jwkSetUri()).build();
        ListaRevocacion revocados = lista.getIfAvailable();
        decoder.setJwtValidator(revocados == null
                ? JwtValidators.createDefaultWithIssuer(propiedades.emisor())
                : new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(propiedades.emisor()),
                        new ValidadorRevocacion(revocados::estaRevocado)));
        return decoder;
    }

    /** Tokens cerrados con «Cerrar sesión» (HU-02), descargados de ms-usuarios cada 30 s. */
    @Bean(destroyMethod = "close")
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix = "bicisafe.jwt", name = "revocados-uri")
    public ListaRevocacion listaRevocacion(PropiedadesJwt propiedades) {
        return new ListaRevocacion(propiedades.revocadosUri(), java.time.Duration.ofSeconds(30));
    }

    static Mono<Void> escribir(ServerWebExchange exchange, HttpStatus estado, String mensaje) {
        var respuesta = exchange.getResponse();
        respuesta.setStatusCode(estado);
        respuesta.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String id = exchange.getRequest().getHeaders().getFirst(CorrelacionId.ENCABEZADO);
        String json = "{\"mensaje\":\"" + mensaje + "\",\"errores\":null,\"correlacionId\":"
                + (id == null ? "null" : "\"" + id + "\"") + ",\"fecha\":\"" + Instant.now() + "\"}";
        DataBuffer buffer = respuesta.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return respuesta.writeWith(Mono.just(buffer));
    }
}
