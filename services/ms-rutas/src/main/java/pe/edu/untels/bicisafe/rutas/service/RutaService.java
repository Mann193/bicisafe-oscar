package pe.edu.untels.bicisafe.rutas.service;

import java.util.List;
import pe.edu.untels.bicisafe.rutas.dto.LugarResponse;
import pe.edu.untels.bicisafe.rutas.dto.RutaResponse;

/** Planificación de rutas en bicicleta (E2). */
public interface RutaService {

    RutaResponse calcular(double latOrigen, double lngOrigen, double latDestino, double lngDestino);

    /** Hasta 6 sugerencias en Lima Metropolitana a partir de 3 caracteres (HU-05). */
    List<LugarResponse> buscarLugares(String texto);

    LugarResponse lugarEn(double latitud, double longitud);
}
