/**
 * Geocodificación a través de ms-rutas (/api/v1/rutas/lugares, HU-05).
 */
import { peticionApi } from './api';
import type { LugarSugerido } from '../types/rutas';

/** Hasta 6 sugerencias de Lima Metropolitana para un texto de 3 o más caracteres. */
export function buscarLugares(texto: string): Promise<LugarSugerido[]> {
  return peticionApi<LugarSugerido[]>({ path: `/api/v1/rutas/lugares?texto=${encodeURIComponent(texto)}` });
}

/** Dirección y distrito de un punto del mapa (para el reporte de incidentes). */
export function lugarEnPunto(lat: number, lng: number): Promise<LugarSugerido> {
  return peticionApi<LugarSugerido>({ path: `/api/v1/rutas/lugares/inverso?lat=${lat}&lng=${lng}` });
}
