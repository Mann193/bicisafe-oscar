package pe.edu.untels.bicisafe.rutas.service;

import java.util.List;
import pe.edu.untels.bicisafe.rutas.domain.Lugar;
import pe.edu.untels.bicisafe.rutas.domain.Punto;
import pe.edu.untels.bicisafe.rutas.domain.Ruta;

/**
 * Puerto del proveedor de rutas y geocodificación (AD-11). Hoy lo implementa
 * {@code OrsAdapter}; cambiar de proveedor solo afecta a ese adaptador.
 */
public interface ProveedorRutas {

    Ruta calcularRutaCiclista(Punto origen, Punto destino);

    List<Lugar> buscarLugares(String texto, int limite);

    Lugar lugarEn(Punto punto);
}
