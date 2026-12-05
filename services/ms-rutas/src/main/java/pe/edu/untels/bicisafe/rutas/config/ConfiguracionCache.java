package pe.edu.untels.bicisafe.rutas.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Caché en memoria de OpenRouteService (cuota de 2 000 rutas al día, R1). */
@Configuration
@EnableCaching
public class ConfiguracionCache {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager("rutas", "lugares", "lugaresInversos");
        manager.setCaffeine(Caffeine.newBuilder().maximumSize(500).expireAfterWrite(Duration.ofMinutes(30)));
        return manager;
    }
}
