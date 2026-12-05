package pe.edu.untels.bicisafe.rutas.service;

import java.util.List;
import pe.edu.untels.bicisafe.rutas.dto.IncidenteCercano;

/** Puerto hacia ms-incidentes: incidentes vigentes cercanos a un trazado (HU-09). */
public interface ProveedorIncidentes {

    /**
     * @param polilinea trazado codificado
     * @return resultado con la lista o con la indicación de que ms-incidentes no respondió
     */
    ResultadoIncidentes cercanos(String polilinea, double radioMetros);

    record ResultadoIncidentes(List<IncidenteCercano> incidentes, boolean disponible) {

        public static ResultadoIncidentes noDisponible() {
            return new ResultadoIncidentes(List.of(), false);
        }
    }
}
