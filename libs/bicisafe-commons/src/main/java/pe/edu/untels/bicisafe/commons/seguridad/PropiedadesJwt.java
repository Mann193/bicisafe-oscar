package pe.edu.untels.bicisafe.commons.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración para validar los JWT firmados con RS256 por ms-usuarios.
 *
 * @param emisor       valor esperado del claim {@code iss}
 * @param clavePublica clave pública RSA en PEM (X.509). Si está vacía se usa {@code jwkSetUri}
 * @param jwkSetUri    URL de la clave pública publicada por ms-usuarios (JWKS)
 * @param revocadosUri URL de la lista de tokens cerrados de ms-usuarios (HU-02); vacía la desactiva
 */
@ConfigurationProperties(prefix = "bicisafe.jwt")
public record PropiedadesJwt(String emisor, String clavePublica, String jwkSetUri, String revocadosUri) {

    public PropiedadesJwt {
        if (emisor == null || emisor.isBlank()) {
            emisor = "bicisafe-lima";
        }
    }

    public boolean revisaRevocados() {
        return revocadosUri != null && !revocadosUri.isBlank();
    }

    public boolean tieneClavePublica() {
        return clavePublica != null && !clavePublica.isBlank();
    }
}
