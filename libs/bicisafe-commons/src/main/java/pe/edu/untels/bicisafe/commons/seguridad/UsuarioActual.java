package pe.edu.untels.bicisafe.commons.seguridad;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Identidad que viaja en el JWT. Los servicios distintos de ms-usuarios solo usan el
 * identificador del usuario (Ley N.° 29733, restricción R5 del DAS).
 */
public record UsuarioActual(UUID id, String correo, String nombre, String rol, Integer reputacion) {

    public static UsuarioActual desde(Jwt jwt) {
        if (jwt == null) {
            return null;
        }
        UUID id = null;
        try {
            id = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            // Los tokens de servicio usan el nombre del servicio como sujeto.
        }
        Object reputacion = jwt.getClaim(Roles.CLAIM_REPUTACION);
        return new UsuarioActual(id, jwt.getClaimAsString(Roles.CLAIM_CORREO),
                jwt.getClaimAsString(Roles.CLAIM_NOMBRE), jwt.getClaimAsString(Roles.CLAIM_ROL),
                reputacion instanceof Number n ? n.intValue() : null);
    }

    public boolean esAdmin() {
        return Roles.ADMIN.equals(rol);
    }
}
