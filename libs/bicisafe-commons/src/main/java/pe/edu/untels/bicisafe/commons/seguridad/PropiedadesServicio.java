package pe.edu.untels.bicisafe.commons.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Identidad del servicio para pedir tokens de servicio a ms-usuarios.
 *
 * @param nombre      nombre del servicio (sujeto del token), por ejemplo {@code ms-rutas}
 * @param secreto     secreto compartido entre servicios (variable de entorno, nunca en el repositorio)
 * @param usuariosUrl URL base de ms-usuarios (AD-06: URL fija en variable de entorno)
 */
@ConfigurationProperties(prefix = "bicisafe.servicio")
public record PropiedadesServicio(String nombre, String secreto, String usuariosUrl) {
}
