package pe.edu.untels.bicisafe.usuarios.evento;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;
import pe.edu.untels.bicisafe.usuarios.service.ReputacionService;

/** Aplica los eventos recibidos una sola vez (guarda el identificador de cada evento). */
@Component
public class ProcesadorEventos {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcesadorEventos.class);

    private final EventoRecibidoRepository recibidos;
    private final ReputacionService reputacionService;

    public ProcesadorEventos(EventoRecibidoRepository recibidos, ReputacionService reputacionService) {
        this.recibidos = recibidos;
        this.reputacionService = reputacionService;
    }

    @Transactional
    public void procesar(EventoDominio evento) {
        if (evento == null || evento.id() == null || evento.tipo() == null) {
            throw new SolicitudInvalidaExcepcion("Evento sin identificador o tipo.");
        }
        if (recibidos.existsById(evento.id())) {
            LOGGER.debug("Evento duplicado ignorado: {}", evento.id());
            return;
        }
        switch (evento.tipo()) {
            case TiposEvento.REPORTE_OCULTADO ->
                    reputacionService.penalizarReporteOcultado(evento.uuid("autorId"));
            case TiposEvento.INCIDENTE_CONFIRMADO_POR_COMUNIDAD ->
                    reputacionService.premiarReporteConfirmado(evento.uuid("autorId"), puntos(evento));
            default -> LOGGER.info("Evento {} sin acción en ms-usuarios", evento.tipo());
        }
        recibidos.save(new EventoRecibido(evento.id(), evento.tipo(), Instant.now()));
    }

    private int puntos(EventoDominio evento) {
        Double valor = evento.numero("puntos");
        return valor == null ? ReputacionService.PUNTOS_CONFIRMADO : valor.intValue();
    }
}
