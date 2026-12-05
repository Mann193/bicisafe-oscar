package pe.edu.untels.bicisafe.alertas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/** ms-alertas: E4 Rutas guardadas y alertas; envío de todos los correos. Dueño del esquema {@code alertas}. */
@SpringBootApplication
@EnableAsync
public class MsAlertasApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsAlertasApplication.class, args);
    }
}
