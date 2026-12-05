package pe.edu.untels.bicisafe.incidentes.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.commons.seguridad.RespuestasSeguridad;
import pe.edu.untels.bicisafe.commons.seguridad.Roles;

/**
 * ms-incidentes vuelve a validar el JWT aunque ya lo haya hecho el gateway (AD-05): sus
 * URL son públicas en Render, así que nadie debe poder saltarse el gateway.
 */
@Configuration
@EnableWebSecurity
public class ConfiguracionSeguridad {

    private static final String BASE = "/api/v1/incidentes";

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, ConvertidorRoles convertidor) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**",
                                "/swagger-ui.html", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, BASE + "/cercanos").hasRole(Roles.SERVICIO)
                        .requestMatchers(HttpMethod.GET, BASE + "/mios").hasAnyRole(Roles.CICLISTA, Roles.ADMIN)
                        .requestMatchers(HttpMethod.GET, BASE, BASE + "/categorias", BASE + "/fotos/**", BASE + "/*")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, BASE, BASE + "/*/votos", BASE + "/*/reportes-abuso")
                        .hasAnyRole(Roles.CICLISTA, Roles.ADMIN)
                        .requestMatchers("/api/v1/admin/**").hasRole(Roles.ADMIN)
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
}
