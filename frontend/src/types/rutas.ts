/**
 * TypeScript types shared by services and components for route planning (E2).
 */

/** Lugar sugerido por GET /api/v1/rutas/lugares (HU-05). */
export interface LugarSugerido {
  nombre: string;
  distrito?: string | null;
  lat: number;
  lng: number;
}

/** Datos para calcular una ruta con GET /api/v1/rutas. */
export interface PuntosRuta {
  latOrigen: number;
  lngOrigen: number;
  latDestino: number;
  lngDestino: number;
}

/** Punto del perfil de elevación; lleva sus coordenadas para resaltarlo en el mapa (HU-08). */
export interface PuntoElevacion {
  distanciaKm: number;
  elevacionMetros: number;
  latitud?: number;
  longitud?: number;
}

/**
 * Bike route returned by the API.
 * `puntos` follows the Leaflet convention: [lat, lng] pairs ordered origin → destination.
 */
export interface RutaPlanificada {
  distanciaKm: number;
  duracionMin: number;
  puntos: [number, number][];
  elevacionGanadaMetros?: number;
  elevacionPerdidaMetros?: number;
  perfilElevacion?: PuntoElevacion[];
  origenNombre?: string;
  destinoNombre?: string;
  /** Incidentes vigentes a menos de 150 m (HU-09). */
  incidentes?: import('./index').Incident[];
  /** false si ms-incidentes no respondió (la ruta igual se muestra). */
  incidentesDisponibles?: boolean;
  aviso?: string | null;
}

/** Saved frequent route (HU-16). */
export interface RutaGuardada {
  id: string;
  nombre: string;
  origenNombre?: string;
  destinoNombre?: string;
  latOrigen: number;
  lngOrigen: number;
  latDestino: number;
  lngDestino: number;
  distanciaKm: number;
  duracionMin: number;
  alertasActivas?: boolean;
  puntos: [number, number][];
  fechaCreacion?: string;
}
