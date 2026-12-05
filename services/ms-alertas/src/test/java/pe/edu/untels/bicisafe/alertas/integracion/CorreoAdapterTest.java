package pe.edu.untels.bicisafe.alertas.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import pe.edu.untels.bicisafe.alertas.integracion.correo.CorreoAdapter;

/** HU-17, criterio 2: el correo incluye nombre de la ruta, categoría y ubicación. */
class CorreoAdapterTest {

    @Test
    void laAlertaIncluyeRutaCategoriaYUbicacion() {
        JavaMailSender remitente = mock(JavaMailSender.class);
        new CorreoAdapter(remitente, "bicisafe@gmail.com")
                .enviarAlertaIncidente("ana@test.pe", "Ana", new pe.edu.untels.bicisafe.alertas.service.ServicioCorreo.AlertaIncidente(
                        "Casa-Trabajo", "Bache", "Av. Arequipa 1200", "Hueco profundo",
                        "https://spa/?incidente=1", "https://spa/?vista=perfil"));
        ArgumentCaptor<SimpleMailMessage> mensaje = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(remitente).send(mensaje.capture());
        assertThat(mensaje.getValue().getTo()).containsExactly("ana@test.pe");
        assertThat(mensaje.getValue().getSubject()).contains("Casa-Trabajo");
        assertThat(mensaje.getValue().getText()).contains("Bache").contains("Av. Arequipa 1200")
                .contains("Descripción: Hueco profundo").contains("https://spa/?incidente=1").contains("https://spa/?vista=perfil");
    }

    @Test
    void unFalloDeSmtpNoSePropaga() {
        JavaMailSender remitente = mock(JavaMailSender.class);
        doThrow(new MailSendException("caído")).when(remitente).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
        CorreoAdapter adaptador = new CorreoAdapter(remitente, "x@y.pe");
        adaptador.enviarVerificacion("a@b.pe", "A", "http://x");
        adaptador.enviarRecuperacion("a@b.pe", "A", "http://y");
        new CorreoAdapter(null, "x@y.pe").enviarVerificacion("a@b.pe", "A", "http://x");
    }
}
