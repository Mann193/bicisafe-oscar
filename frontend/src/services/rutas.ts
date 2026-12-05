/**
 * Rutas (ms-rutas, /api/v1/rutas) y rutas guardadas (ms-alertas, /api/v1/rutas-guardadas),
 * siempre a través del API Gateway.
 */
import { peticionApi } from './api';
import { IncidenteDto, mapDtoToIncident } from './incidenteService';
import type { PuntoElevacion, PuntosRuta, RutaGuardada, RutaPlanificada } from '../types/rutas';

interface RutaResponseBackend {
  distanciaKm: number;
  duracionMin: number;
  puntoRecorrido: [number, number][];
  elevacionGanadaMetros?: number;
  elevacionPerdidaMetros?: number;
  perfilElevacion?: PuntoElevacion[];
  incidentes?: IncidenteDto[];
  incidentesDisponibles?: boolean;
  aviso?: string | null;
}

/**
 * Calcula la ruta en bicicleta con su perfil de elevación y los incidentes vigentes a
 * menos de 150 m (HU-07 a HU-09), en una sola petición.
 */
export async function calcularRuta(puntos: PuntosRuta): Promise<RutaPlanificada> {
  const query = new URLSearchParams({
    latOrigen: puntos.latOrigen.toString(),
    lngOrigen: puntos.lngOrigen.toString(),
    latDestino: puntos.latDestino.toString(),
    lngDestino: puntos.lngDestino.toString(),
  });
  const r = await peticionApi<RutaResponseBackend>({ path: `/api/v1/rutas?${query}` });
  return {
    distanciaKm: r.distanciaKm,
    duracionMin: r.duracionMin,
    puntos: r.puntoRecorrido,
    elevacionGanadaMetros: r.elevacionGanadaMetros,
    elevacionPerdidaMetros: r.elevacionPerdidaMetros,
    perfilElevacion: r.perfilElevacion ?? [],
    incidentes: (r.incidentes ?? []).map(mapDtoToIncident),
    incidentesDisponibles: r.incidentesDisponibles ?? true,
    aviso: r.aviso ?? null,
  };
}

/** Guarda una ruta frecuente (HU-16). */
export function guardarRutaApi(
  datos: {
    nombre: string;
    origenNombre?: string;
    destinoNombre?: string;
    distanciaKm: number;
    duracionMin: number;
    puntos: [number, number][];
  },
  token: string
): Promise<RutaGuardada> {
  return peticionApi<RutaGuardada>({ path: '/api/v1/rutas-guardadas', method: 'POST', body: datos, token });
}

export function listarRutasGuardadasApi(token: string): Promise<RutaGuardada[]> {
  return peticionApi<RutaGuardada[]>({ path: '/api/v1/rutas-guardadas', token });
}

export function eliminarRutaGuardadaApi(id: string, token: string): Promise<{ mensaje: string }> {
  return peticionApi<{ mensaje: string }>({ path: `/api/v1/rutas-guardadas/${id}`, method: 'DELETE', token });
}

/** Activa o desactiva las alertas por correo de una ruta guardada (HU-17). */
export function cambiarAlertasRutaApi(id: string, activas: boolean, token: string): Promise<RutaGuardada> {
  return peticionApi<RutaGuardada>({
    path: `/api/v1/rutas-guardadas/${id}/alertas`, method: 'PATCH', body: { activas }, token,
  });
}
