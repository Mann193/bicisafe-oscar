package pe.edu.untels.bicisafe.alertas.integracion.correo;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import pe.edu.untels.bicisafe.alertas.service.ServicioCorreo;

@Configuration
public class ConfiguracionCorreo {

    @Bean
    public ServicioCorreo servicioCorreo(ObjectProvider<JavaMailSender> remitente,
                                         @Value("${spring.mail.username:}") String usuario,
                                         @Value("${bicisafe.correo.remitente:${spring.mail.username:no-reply@bicisafe.pe}}")
                                         String direccion) {
        JavaMailSender disponible = usuario.isBlank() ? null : remitente.getIfAvailable();
        return new CorreoAdapter(disponible, direccion);
    }
}
