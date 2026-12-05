/**
 * Panel de administración (E5): parámetros y categorías de ms-incidentes, estadísticas de
 * ms-incidentes y de ms-usuarios. Solo rol ADMIN.
 */
import { peticionApi } from './api';
import type { CategoriaIncidente } from '../types';

export interface Parametro {
  clave: string;
  valor: number;
  descripcion: string;
  valorMinimo: number;
  valorMaximo: number;
  actualizadoPor?: string | null;
  fechaActualizacion?: string | null;
}

export interface CambioParametro {
  clave: string;
  valorAnterior: number;
  valorNuevo: number;
  usuarioId: string;
  fecha: string;
}

export interface Conteo {
  clave: string;
  total: number;
}

export interface EstadisticasIncidentes {
  desde: string;
  hasta: string;
  total: number;
  porDistrito: Conteo[];
  porCategoria: Conteo[];
  porEstado: Conteo[];
}

export interface EstadisticasUsuarios {
  totalUsuarios: number;
  activos: number;
  pendientesVerificacion: number;
  bloqueados: number;
  reputacionPromedio: number;
  distribucionReputacion: Conteo[];
  registrosPorMes: Conteo[];
}

export type DatosCategoria = Omit<CategoriaIncidente, 'id'>;

export const listarParametros = (token: string) =>
  peticionApi<Parametro[]>({ path: '/api/v1/admin/parametros', token });

export const actualizarParametro = (clave: string, valor: number, token: string) =>
  peticionApi<Parametro>({ path: `/api/v1/admin/parametros/${clave}`, method: 'PUT', body: { valor }, token });

export const historialParametros = (token: string) =>
  peticionApi<CambioParametro[]>({ path: '/api/v1/admin/parametros/historial', token });

export const listarCategoriasAdmin = (token: string) =>
  peticionApi<CategoriaIncidente[]>({ path: '/api/v1/admin/categorias', token });

export const crearCategoria = (datos: DatosCategoria, token: string) =>
  peticionApi<CategoriaIncidente>({ path: '/api/v1/admin/categorias', method: 'POST', body: datos, token });

export const actualizarCategoria = (id: string, datos: DatosCategoria, token: string) =>
  peticionApi<CategoriaIncidente>({ path: `/api/v1/admin/categorias/${id}`, method: 'PUT', body: datos, token });

export const estadisticasIncidentes = (desde: string, hasta: string, token: string) =>
  peticionApi<EstadisticasIncidentes>({
    path: `/api/v1/admin/estadisticas/incidentes?desde=${desde}&hasta=${hasta}`, token,
  });

export const estadisticasUsuarios = (token: string) =>
  peticionApi<EstadisticasUsuarios>({ path: '/api/v1/admin/estadisticas/usuarios', token });
