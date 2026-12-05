package pe.edu.untels.bicisafe.incidentes.validacion;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Component;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.commons.error.LimiteExcedidoExcepcion;
import pe.edu.untels.bicisafe.incidentes.admin.ParametroService;
import pe.edu.untels.bicisafe.incidentes.domain.Categoria;
import pe.edu.untels.bicisafe.incidentes.repository.IncidenteRepository;

/**
 * Reglas que se aplican antes de aceptar un reporte (HU-11 y respuesta al riesgo R-12):
 * límite diario de reportes por usuario y detección de duplicados cercanos.
 */
@Component
public class ValidadorReportes {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final IncidenteRepository incidentes;
    private final ParametroService parametros;

    public ValidadorReportes(IncidenteRepository incidentes, ParametroService parametros) {
        this.incidentes = incidentes;
        this.parametros = parametros;
    }

    public void validar(UUID autorId, Categoria categoria, double latitud, double longitud, Instant ahora) {
        int limite = parametros.valor(ParametroService.LIMITE_REPORTES_DIARIOS, 10);
        Instant inicioDelDia = LocalDate.ofInstant(ahora, LIMA).atStartOfDay(LIMA).toInstant();
        if (incidentes.countByAutorIdAndFechaCreacionGreaterThanEqual(autorId, inicioDelDia) >= limite) {
            throw new LimiteExcedidoExcepcion("Alcanzaste el límite de " + limite + " reportes por día.");
        }
        int radio = parametros.valor(ParametroService.RADIO_DUPLICADO_M, 50);
        int ventanaHoras = parametros.valor(ParametroService.VENTANA_DUPLICADO_H, 24);
        if (incidentes.existeDuplicado(categoria.getId(), latitud, longitud, radio, ahora,
                ahora.minus(java.time.Duration.ofHours(ventanaHoras)))) {
            throw new ConflictoExcepcion("ubicacion", "Ya se reportó un incidente de " + categoria.getNombre().toLowerCase()
                    + " a menos de " + radio + " m en las últimas " + ventanaHoras
                    + " horas. Confírmalo en lugar de crear uno nuevo.");
        }
    }
}
