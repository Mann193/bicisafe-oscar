package pe.edu.untels.bicisafe.alertas.integracion.correo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import pe.edu.untels.bicisafe.alertas.service.ServicioCorreo;

/**
 * Envía los correos con Spring Mail por SMTP con STARTTLS (Gmail). Es asíncrono: un fallo
 * se registra en el log y no afecta al usuario que originó el evento (paso 9, Tabla 20).
 * Sin servidor SMTP configurado (desarrollo), solo registra el correo en el log.
 */
public class CorreoAdapter implements ServicioCorreo {

    private static final Logger LOGGER = LoggerFactory.getLogger(CorreoAdapter.class);

    private final JavaMailSender remitente;
    private final String direccionRemitente;

    public CorreoAdapter(JavaMailSender remitente, String direccionRemitente) {
        this.remitente = remitente;
        this.direccionRemitente = direccionRemitente;
    }

    @Override
    @Async
    public void enviarVerificacion(String destinatario, String nombre, String enlace) {
        enviar(destinatario, "BiciSafe Lima: confirma tu cuenta",
                "Hola, " + nombre + ":\n\n"
                        + "Gracias por registrarte en BiciSafe Lima. Confirma tu correo en el siguiente enlace "
                        + "(válido por 24 horas):\n\n" + enlace + "\n\n"
                        + "Si no creaste esta cuenta, ignora este mensaje.\n\nEl equipo de BiciSafe Lima");
    }

    @Override
    @Async
    public void enviarRecuperacion(String destinatario, String nombre, String enlace) {
        enviar(destinatario, "BiciSafe Lima: restablece tu contraseña",
                "Hola, " + nombre + ":\n\n"
                        + "Recibimos una solicitud para restablecer tu contraseña. Usa este enlace de un solo uso "
                        + "(válido por 15 minutos):\n\n" + enlace + "\n\n"
                        + "Si no lo solicitaste, ignora este mensaje.\n\nEl equipo de BiciSafe Lima");
    }

    @Override
    @Async
    public void enviarAlertaIncidente(String destinatario, String nombre, AlertaIncidente alerta) {
        enviar(destinatario, "BiciSafe Lima: incidente confirmado en tu ruta «" + alerta.nombreRuta() + "»",
                "Hola, " + nombre + ":\n\n"
                        + "La comunidad confirmó un incidente cerca de tu ruta guardada «" + alerta.nombreRuta() + "».\n\n"
                        + "Categoría: " + alerta.categoria() + "\n"
                        + "Ubicación: " + alerta.ubicacion() + "\n"
                        + (alerta.descripcion() == null ? "" : "Descripción: " + alerta.descripcion() + "\n")
                        + "\nVer en el mapa: " + alerta.enlaceMapa() + "\n\n"
                        + "Toma precauciones o elige un desvío.\n\n"
                        + "¿No quieres recibir estas alertas? Desactívalas en tu perfil: " + alerta.enlaceAlertas()
                        + "\n\nEl equipo de BiciSafe Lima");
    }

    private void enviar(String destinatario, String asunto, String cuerpo) {
        if (remitente == null) {
            LOGGER.info("[correo no enviado: SMTP sin configurar] Para: {} | Asunto: {}\n{}", destinatario, asunto,
                    cuerpo);
            return;
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(direccionRemitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject(asunto);
        mensaje.setText(cuerpo);
        try {
            remitente.send(mensaje);
            LOGGER.info("Correo «{}» enviado a {}", asunto, destinatario);
        } catch (MailException e) {
            LOGGER.error("No se pudo enviar el correo «{}» a {}: {}", asunto, destinatario, e.getMessage());
        }
    }
}
