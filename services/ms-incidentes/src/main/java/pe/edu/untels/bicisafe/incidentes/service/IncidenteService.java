package pe.edu.untels.bicisafe.incidentes.service;

import java.util.List;
import java.util.UUID;
import pe.edu.untels.bicisafe.incidentes.domain.TipoVoto;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteRequest;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteResponse;

/** Reporte y validación comunitaria de incidentes (E3). */
public interface IncidenteService {

    /** Incidentes vigentes del mapa (HU-10). {@code usuarioId} puede ser nulo (visitante). */
    List<IncidenteResponse> listarVigentes(UUID usuarioId);

    IncidenteResponse obtener(UUID id, UUID usuarioId);

    /** Historial de reportes del autor, en cualquier estado (HU-04, HU-13). */
    List<IncidenteResponse> listarDelAutor(UUID autorId);

    /** Registra un reporte; aplica el límite diario y la detección de duplicados (HU-11). */
    IncidenteResponse reportar(IncidenteRequest solicitud, byte[] foto, UUID autorId);

    /**
     * Confirmar (HU-12) o marcar «ya no existe» (HU-13). Un voto por usuario e incidente.
     * La confirmación de un usuario con reputación máxima cuenta doble.
     */
    IncidenteResponse votar(UUID incidenteId, TipoVoto tipo, UUID usuarioId, Integer reputacion);

    /** Reporte de incidente inapropiado (HU-14). */
    IncidenteResponse reportarAbuso(UUID incidenteId, String motivo, String comentario, UUID usuarioId);

    /** Incidentes vigentes cercanos a un trazado en polilínea codificada (HU-09; lo usa ms-rutas). */
    List<IncidenteResponse> cercanosATrazado(String polilinea, Double radioMetros);

    /** Consolida el estado Expirado (HU-15). Devuelve cuántos incidentes cambiaron. */
    int expirarVencidos();

    byte[] leerFoto(String ruta);
}
