package pe.edu.untels.bicisafe.alertas.service;

/**
 * Puerto de envío de correos; lo implementa {@code CorreoAdapter} con Spring Mail (Gmail SMTP).
 * ms-alertas envía todos los correos del sistema (Tabla 12 del DAS).
 */
public interface ServicioCorreo {

    void enviarVerificacion(String destinatario, String nombre, String enlace);

    void enviarRecuperacion(String destinatario, String nombre, String enlace);

    /** HU-17: ruta, categoría, ubicación y descripción, con enlaces al mapa y para desactivar alertas. */
    void enviarAlertaIncidente(String destinatario, String nombre, AlertaIncidente alerta);

    record AlertaIncidente(String nombreRuta, String categoria, String ubicacion, String descripcion,
                           String enlaceMapa, String enlaceAlertas) {
    }
}
