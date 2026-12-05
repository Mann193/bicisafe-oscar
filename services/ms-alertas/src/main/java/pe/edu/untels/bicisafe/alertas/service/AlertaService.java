package pe.edu.untels.bicisafe.alertas.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.alertas.domain.AlertaEnviada;
import pe.edu.untels.bicisafe.alertas.domain.Destinatario;
import pe.edu.untels.bicisafe.alertas.domain.RutaGuardada;
import pe.edu.untels.bicisafe.alertas.repository.AlertaEnviadaRepository;
import pe.edu.untels.bicisafe.alertas.repository.DestinatarioRepository;
import pe.edu.untels.bicisafe.alertas.repository.RutaGuardadaRepository;

/**
 * Busca con PostGIS las rutas guardadas a 500 m o menos de un incidente confirmado y envía
 * un correo por cada ruta afectada (HU-17, pasos 8 y 9 del diagrama dinámico).
 */
@Service
public class AlertaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AlertaService.class);

    private final RutaGuardadaRepository rutas;
    private final DestinatarioRepository destinatarios;
    private final AlertaEnviadaRepository alertas;
    private final ServicioCorreo correo;
    private final double radioMetros;

    public AlertaService(RutaGuardadaRepository rutas, DestinatarioRepository destinatarios,
                         AlertaEnviadaRepository alertas, ServicioCorreo correo,
                         @Value("${bicisafe.alertas.radio-metros:500}") double radioMetros) {
        this.rutas = rutas;
        this.destinatarios = destinatarios;
        this.alertas = alertas;
        this.correo = correo;
        this.radioMetros = radioMetros;
    }

    /** Devuelve cuántas alertas se enviaron. */
    @Transactional
    public int notificarIncidenteConfirmado(UUID incidenteId, String categoria, String ubicacion,
                                            double latitud, double longitud) {
        List<RutaGuardada> afectadas = rutas.buscarAfectadas(latitud, longitud, radioMetros);
        int enviadas = 0;
        for (RutaGuardada ruta : afectadas) {
            if (alertas.existsByIncidenteIdAndRutaId(incidenteId, ruta.getId())) {
                continue;
            }
            Destinatario destinatario = destinatarios.findById(ruta.getUsuarioId()).orElse(null);
            if (destinatario == null) {
                LOGGER.warn("Sin correo para el usuario {}; no se envía la alerta de la ruta {}",
                        ruta.getUsuarioId(), ruta.getId());
                continue;
            }
            alertas.save(new AlertaEnviada(incidenteId, ruta.getId(), ruta.getUsuarioId(), Instant.now()));
            correo.enviarAlertaIncidente(destinatario.getCorreo(), destinatario.getNombre(), ruta.getNombre(),
                    categoria, ubicacion);
            enviadas++;
        }
        LOGGER.info("Incidente {} confirmado: {} rutas afectadas, {} alertas enviadas", incidenteId,
                afectadas.size(), enviadas);
        return enviadas;
    }
}
