package pe.edu.untels.bicisafe.rutas.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Circuit breaker de ms-rutas hacia ms-incidentes: se abre si falla la mitad de las últimas
 * 10 llamadas y deja de llamar 30 s; cada llamada tiene un límite de 4 s.
 */
@Configuration
public class ConfiguracionResiliencia {

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> configuracionPorDefecto(
            @Value("${bicisafe.incidentes.limite-llamada-ms:4000}") long limiteMs) {
        return fabrica -> fabrica.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofMillis(limiteMs)).build())
                .circuitBreakerConfig(CircuitBreakerConfig.custom()
                        .slidingWindowSize(10)
                        .minimumNumberOfCalls(5)
                        .failureRateThreshold(50)
                        .waitDurationInOpenState(Duration.ofSeconds(30))
                        .permittedNumberOfCallsInHalfOpenState(2)
                        .build())
                .build());
    }
}
