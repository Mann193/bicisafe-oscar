package pe.edu.untels.bicisafe.gateway.config;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;

/** CORS solo en el gateway: la SPA (Vercel) solo conoce la URL del API Gateway (AD-08). */
@Configuration
public class ConfiguracionCors {

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${bicisafe.cors.origenes:http://localhost:3000,http://localhost:5173}") String origenes) {
        CorsConfiguration configuracion = new CorsConfiguration();
        List<String> lista = Arrays.stream(origenes.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        configuracion.setAllowedOriginPatterns(lista);
        configuracion.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuracion.setAllowedHeaders(List.of("Authorization", "Content-Type", CorrelacionId.ENCABEZADO));
        configuracion.setExposedHeaders(List.of(CorrelacionId.ENCABEZADO, "Retry-After"));
        configuracion.setMaxAge(Duration.ofHours(1));
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", configuracion);
        return fuente;
    }
}
