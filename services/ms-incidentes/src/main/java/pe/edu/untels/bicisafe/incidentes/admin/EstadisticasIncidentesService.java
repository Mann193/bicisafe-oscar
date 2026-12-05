package pe.edu.untels.bicisafe.incidentes.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.incidentes.dto.EstadisticasIncidentesResponse;
import pe.edu.untels.bicisafe.incidentes.dto.EstadisticasIncidentesResponse.Conteo;
import pe.edu.untels.bicisafe.incidentes.repository.IncidenteRepository;

/** Estadísticas de incidentes por distrito, categoría y estado, con filtro de fechas (HU-20). */
@Service
public class EstadisticasIncidentesService {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final IncidenteRepository incidentes;

    public EstadisticasIncidentesService(IncidenteRepository incidentes) {
        this.incidentes = incidentes;
    }

    @Transactional(readOnly = true)
    public EstadisticasIncidentesResponse calcular(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now(LIMA);
        LocalDate inicio = desde != null ? desde : fin.minusDays(30);
        if (inicio.isAfter(fin)) {
            throw new SolicitudInvalidaExcepcion("desde", "La fecha inicial no puede ser posterior a la final.");
        }
        Instant i = inicio.atStartOfDay(LIMA).toInstant();
        Instant f = fin.plusDays(1).atStartOfDay(LIMA).toInstant();
        List<Conteo> porEstado = convertir(incidentes.contarPorEstado(i, f));
        long total = porEstado.stream().mapToLong(Conteo::total).sum();
        return new EstadisticasIncidentesResponse(inicio, fin, total,
                convertir(incidentes.contarPorDistrito(i, f)),
                convertir(incidentes.contarPorCategoria(i, f)),
                porEstado);
    }

    private static List<Conteo> convertir(List<IncidenteRepository.ConteoAgrupado> filas) {
        return filas.stream().map(f -> new Conteo(f.getClave(), f.getTotal())).toList();
    }
}
