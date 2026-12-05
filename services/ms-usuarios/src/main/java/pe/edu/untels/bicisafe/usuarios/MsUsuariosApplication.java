package pe.edu.untels.bicisafe.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** ms-usuarios: E1 Gestión de usuarios y perfiles. Dueño del esquema {@code usuarios}. */
@SpringBootApplication
@EnableScheduling
@EnableAsync
public class MsUsuariosApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsUsuariosApplication.class, args);
    }
}
