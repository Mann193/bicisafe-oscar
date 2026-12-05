package pe.edu.untels.bicisafe.incidentes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** ms-incidentes: E3 Reporte y validación comunitaria + E5 parámetros. Dueño del esquema {@code incidentes}. */
@SpringBootApplication
@EnableScheduling
@EnableAsync
public class MsIncidentesApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsIncidentesApplication.class, args);
    }
}
