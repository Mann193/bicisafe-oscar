package pe.edu.untels.bicisafe.usuarios.service;

import pe.edu.untels.bicisafe.usuarios.dto.RespuestaMensaje;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRegistro;

/** Registro de cuentas y verificación del correo (HU-01). */
public interface ServicioRegistro {

    /** Crea la cuenta pendiente y registra el evento UsuarioRegistrado (ms-alertas envía el correo). */
    RespuestaMensaje registrar(SolicitudRegistro solicitud);

    /** Activa la cuenta con el token del enlace enviado por correo. */
    RespuestaMensaje verificarCorreo(String token);
}
