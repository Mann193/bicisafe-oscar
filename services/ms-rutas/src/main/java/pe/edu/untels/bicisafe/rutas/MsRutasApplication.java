package pe.edu.untels.bicisafe.rutas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** ms-rutas: E2 Planificación de rutas. Sin base de datos (solo caché en memoria). */
@SpringBootApplication
public class MsRutasApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsRutasApplication.class, args);
    }
}
