package pe.edu.untels.bicisafe.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * API Gateway de BiciSafe Lima (AD-02): punto de entrada único de la SPA. Enruta por
 * prefijo, valida el JWT, aplica CORS y el límite de peticiones y añade el ID de
 * correlación. No contiene lógica de negocio.
 */
@SpringBootApplication
@EnableScheduling
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
