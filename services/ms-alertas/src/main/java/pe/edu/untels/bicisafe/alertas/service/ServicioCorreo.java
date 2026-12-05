package pe.edu.untels.bicisafe.alertas.service;

/**
 * Puerto de envío de correos; lo implementa {@code CorreoAdapter} con Spring Mail (Gmail SMTP).
 * ms-alertas envía todos los correos del sistema (Tabla 12 del DAS).
 */
public interface ServicioCorreo {

    void enviarVerificacion(String destinatario, String nombre, String enlace);

    void enviarRecuperacion(String destinatario, String nombre, String enlace);

    void enviarAlertaIncidente(String destinatario, String nombre, String nombreRuta, String categoria,
                               String ubicacion);
}
