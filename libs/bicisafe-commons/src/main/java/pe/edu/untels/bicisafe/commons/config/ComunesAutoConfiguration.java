package pe.edu.untels.bicisafe.commons.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.client.RestClient;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionIdFiltro;
import pe.edu.untels.bicisafe.commons.correlacion.PropagadorCorrelacion;
import pe.edu.untels.bicisafe.commons.error.ManejadorGlobalExcepciones;
import pe.edu.untels.bicisafe.commons.seguridad.ClienteTokenServicio;
import pe.edu.untels.bicisafe.commons.seguridad.PropiedadesServicio;

/**
 * Configuración técnica común de los microservicios servlet: ID de correlación,
 * formato de errores y cliente de tokens de servicio. No aplica al API Gateway (reactivo).
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(PropiedadesServicio.class)
public class ComunesAutoConfiguration {

    @Bean
    public FilterRegistrationBean<CorrelacionIdFiltro> filtroCorrelacion() {
        FilterRegistrationBean<CorrelacionIdFiltro> registro = new FilterRegistrationBean<>(new CorrelacionIdFiltro());
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registro;
    }

    @Bean
    @ConditionalOnMissingBean
    public ManejadorGlobalExcepciones manejadorGlobalExcepciones() {
        return new ManejadorGlobalExcepciones();
    }

    @Bean
    public RestClientCustomizer propagadorCorrelacion() {
        return constructor -> constructor.requestInterceptor(new PropagadorCorrelacion());
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "bicisafe.servicio", name = "secreto")
    public ClienteTokenServicio clienteTokenServicio(PropiedadesServicio propiedades, RestClient.Builder constructor) {
        return new ClienteTokenServicio(propiedades, constructor);
    }
}
