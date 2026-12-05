package pe.edu.untels.bicisafe.commons.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import pe.edu.untels.bicisafe.commons.seguridad.ClavesRsa;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.commons.seguridad.PropiedadesJwt;

/**
 * Validación del JWT en cada servicio (defensa en profundidad, AD-05): firma RS256 con la
 * clave pública de ms-usuarios, vigencia y emisor. ms-usuarios define su propio decoder.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(name = "org.springframework.security.oauth2.jwt.NimbusJwtDecoder")
@EnableConfigurationProperties(PropiedadesJwt.class)
public class SeguridadJwtAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtDecoder jwtDecoder(PropiedadesJwt propiedades) {
        NimbusJwtDecoder decoder = propiedades.tieneClavePublica()
                ? NimbusJwtDecoder.withPublicKey(ClavesRsa.leerPublica(propiedades.clavePublica())).build()
                : NimbusJwtDecoder.withJwkSetUri(propiedades.jwkSetUri()).build();
        OAuth2TokenValidator<Jwt> validador = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(propiedades.emisor()));
        decoder.setJwtValidator(validador);
        return decoder;
    }

    @Bean
    @ConditionalOnMissingBean
    public ConvertidorRoles convertidorRoles() {
        return new ConvertidorRoles();
    }
}
