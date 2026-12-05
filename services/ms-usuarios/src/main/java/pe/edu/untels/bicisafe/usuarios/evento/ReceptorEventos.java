package pe.edu.untels.bicisafe.usuarios.evento;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;

/**
 * Recepción de eventos de otros servicios (POST /eventos, solo rol SERVICIO, no expuesto
 * por el gateway). Responde 202 Accepted.
 */
@RestController
public class ReceptorEventos {

    private final ProcesadorEventos procesador;

    public ReceptorEventos(ProcesadorEventos procesador) {
        this.procesador = procesador;
    }

    @PostMapping(EventoDominio.RUTA_RECEPCION)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void recibir(@RequestBody EventoDominio evento) {
        procesador.procesar(evento);
    }
}
