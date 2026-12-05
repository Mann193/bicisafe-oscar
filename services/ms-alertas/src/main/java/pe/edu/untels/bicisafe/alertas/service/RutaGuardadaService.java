package pe.edu.untels.bicisafe.alertas.service;

import java.util.List;
import java.util.UUID;
import pe.edu.untels.bicisafe.alertas.dto.GuardarRutaRequest;
import pe.edu.untels.bicisafe.alertas.dto.RutaGuardadaResponse;

/** Rutas frecuentes del ciclista (HU-16). */
public interface RutaGuardadaService {

    RutaGuardadaResponse guardar(UUID usuarioId, GuardarRutaRequest solicitud);

    List<RutaGuardadaResponse> listar(UUID usuarioId);

    RutaGuardadaResponse obtener(UUID id, UUID usuarioId);

    void eliminar(UUID id, UUID usuarioId);

    RutaGuardadaResponse cambiarAlertas(UUID id, UUID usuarioId, boolean activas);
}
