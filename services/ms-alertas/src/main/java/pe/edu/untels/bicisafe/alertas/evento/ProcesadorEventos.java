package pe.edu.untels.bicisafe.alertas.evento;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.alertas.service.AlertaService;
import pe.edu.untels.bicisafe.alertas.service.DestinatarioService;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;

/** Aplica cada evento una sola vez: guarda su identificador en la misma transacción. */
@Component
public class ProcesadorEventos {

    static final String USUARIO_REGISTRADO = "UsuarioRegistrado";
    static final String RECUPERACION_SOLICITADA = "RecuperacionSolicitada";
    static final String CUENTA_ELIMINADA = "CuentaEliminada";
    static final String INCIDENTE_CONFIRMADO = "IncidenteConfirmado";

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcesadorEventos.class);

    private final EventoRecibidoRepository recibidos;
    private final DestinatarioService destinatarios;
    private final AlertaService alertas;

    public ProcesadorEventos(EventoRecibidoRepository recibidos, DestinatarioService destinatarios,
                             AlertaService alertas) {
        this.recibidos = recibidos;
        this.destinatarios = destinatarios;
        this.alertas = alertas;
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
            case USUARIO_REGISTRADO -> destinatarios.usuarioRegistrado(evento.uuid("usuarioId"),
                    evento.texto("correo"), evento.texto("nombre"), evento.texto("enlace"));
            case RECUPERACION_SOLICITADA -> destinatarios.recuperacionSolicitada(evento.uuid("usuarioId"),
                    evento.texto("correo"), evento.texto("nombre"), evento.texto("enlace"));
            case CUENTA_ELIMINADA -> destinatarios.cuentaEliminada(evento.uuid("usuarioId"));
            case INCIDENTE_CONFIRMADO -> alertas.notificarIncidenteConfirmado(evento.uuid("incidenteId"),
                    evento.texto("categoria"), evento.texto("ubicacion"), evento.texto("descripcion"),
                    evento.numero("latitud"),
                    evento.numero("longitud"));
            default -> LOGGER.info("Evento {} sin acción en ms-alertas", evento.tipo());
        }
        recibidos.save(new EventoRecibido(evento.id(), evento.tipo(),
                evento.emisor() == null ? "desconocido" : evento.emisor(), Instant.now()));
    }
}
