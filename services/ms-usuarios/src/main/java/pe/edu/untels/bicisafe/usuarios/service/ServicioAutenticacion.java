package pe.edu.untels.bicisafe.usuarios.service;

import java.util.Map;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaAutenticacion;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaTokenServicio;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudLogin;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRecuperarPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRestablecerPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudTokenServicio;

/** Inicio de sesión (HU-02), recuperación de contraseña (HU-03) y tokens (AD-05). */
public interface ServicioAutenticacion {

    RespuestaAutenticacion iniciarSesion(SolicitudLogin solicitud);

    void solicitarRecuperacion(SolicitudRecuperarPassword solicitud);

    void restablecerPassword(SolicitudRestablecerPassword solicitud);

    RespuestaTokenServicio emitirTokenServicio(SolicitudTokenServicio solicitud);

    /** Clave pública (JWKS) para que el gateway y los servicios validen los JWT. */
    Map<String, Object> clavePublica();
}
