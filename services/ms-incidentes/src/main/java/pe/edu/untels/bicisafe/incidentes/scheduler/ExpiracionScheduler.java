package pe.edu.untels.bicisafe.incidentes.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pe.edu.untels.bicisafe.incidentes.service.IncidenteService;

/**
 * Tarea programada cada minuto que pasa a Expirado los incidentes vencidos (HU-15).
 * Solo mantiene el orden de los datos: las consultas ya filtran la vigencia (AD-13).
 */
@Component
public class ExpiracionScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ExpiracionScheduler.class);

    private final IncidenteService incidenteService;

    public ExpiracionScheduler(IncidenteService incidenteService) {
        this.incidenteService = incidenteService;
    }

    @Scheduled(fixedRate = 60_000, initialDelay = 10_000)
    public void expirar() {
        int expirados = incidenteService.expirarVencidos();
        if (expirados > 0) {
            LOGGER.info("{} incidentes pasaron a Expirado", expirados);
        }
    }
}
