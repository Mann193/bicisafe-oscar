package pe.edu.untels.bicisafe.usuarios.service;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;

/**
 * Reputación comunitaria (HU-04 y HU-14). Se actualiza con los eventos de ms-incidentes:
 * ReporteOcultado resta 5 puntos e IncidenteConfirmadoPorComunidad suma puntos al autor.
 */
@Service
public class ReputacionService {

    public static final int PUNTOS_OCULTADO = -5;
    public static final int PUNTOS_CONFIRMADO = 2;

    private static final Logger LOGGER = LoggerFactory.getLogger(ReputacionService.class);

    private final UsuarioRepository usuarios;

    public ReputacionService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Transactional
    public void penalizarReporteOcultado(UUID autorId) {
        ajustar(autorId, PUNTOS_OCULTADO);
    }

    @Transactional
    public void premiarReporteConfirmado(UUID autorId, int puntos) {
        ajustar(autorId, Math.max(0, puntos));
    }

    private void ajustar(UUID autorId, int puntos) {
        if (autorId == null) {
            return;
        }
        usuarios.findById(autorId).ifPresentOrElse(
                usuario -> usuario.ajustarReputacion(puntos),
                () -> LOGGER.info("El autor {} ya no existe; no se ajusta la reputación", autorId));
    }
}
