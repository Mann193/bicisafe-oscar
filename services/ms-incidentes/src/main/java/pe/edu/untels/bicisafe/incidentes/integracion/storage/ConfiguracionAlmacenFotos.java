package pe.edu.untels.bicisafe.incidentes.integracion.storage;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import pe.edu.untels.bicisafe.incidentes.service.AlmacenFotos;

/** Elige Supabase Storage si hay credenciales; si no, el almacén local de desarrollo. */
@Configuration
public class ConfiguracionAlmacenFotos {

    @Bean
    public AlmacenFotos almacenFotos(RestClient.Builder constructor,
                                     @Value("${bicisafe.supabase.url:}") String url,
                                     @Value("${bicisafe.supabase.clave-servicio:}") String clave,
                                     @Value("${bicisafe.supabase.bucket:fotos-incidentes}") String bucket,
                                     @Value("${bicisafe.fotos.directorio:./data/fotos}") String directorio,
                                     @Value("${bicisafe.fotos.url-publica:http://localhost:8080}") String urlPublica) {
        if (!url.isBlank() && !clave.isBlank()) {
            return new FotoStorageAdapter(constructor, url, clave, bucket);
        }
        LoggerFactory.getLogger(ConfiguracionAlmacenFotos.class)
                .warn("Supabase Storage no configurado: las fotos se guardan en {}", directorio);
        return new FotoLocalAdapter(directorio, urlPublica);
    }
}
