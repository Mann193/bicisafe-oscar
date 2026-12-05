/**
 * Acceso a ms-incidentes a través del API Gateway (/api/v1/incidentes, Tabla 13 del DAS).
 */
import { peticionApi, peticionMultipart } from './api';
import type { CategoriaIncidente, Incident, IncidentStatus, TipoVoto } from '../types';

/** Datos del formulario de reporte (HU-11). */
export interface NuevoReporte {
  categoria: string;
  titulo: string;
  descripcion: string;
  ubicacionTexto: string;
  distrito?: string | null;
  latitud: number;
  longitud: number;
}

/** Incidentes vigentes del mapa (HU-10). Con token, incluye el voto del usuario. */
export async function fetchIncidentesActivos(token?: string | null): Promise<Incident[]> {
  const datos = await peticionApi<IncidenteDto[]>({ path: '/api/v1/incidentes', token });
  return datos.map(mapDtoToIncident);
}

/** Historial de reportes del usuario, en cualquier estado (HU-04). */
export async function fetchMisIncidentes(token: string): Promise<Incident[]> {
  const datos = await peticionApi<IncidenteDto[]>({ path: '/api/v1/incidentes/mios', token });
  return datos.map(mapDtoToIncident);
}

/** Categorías activas para el formulario (HU-19). */
export function fetchCategorias(): Promise<CategoriaIncidente[]> {
  return peticionApi<CategoriaIncidente[]>({ path: '/api/v1/incidentes/categorias' });
}

/** Reporta un incidente con foto opcional (multipart, la foto ya viene comprimida). */
export async function reportarIncidenteApi(reporte: NuevoReporte, foto: Blob | null, token: string): Promise<Incident> {
  const formulario = new FormData();
  formulario.append('datos', new Blob([JSON.stringify(reporte)], { type: 'application/json' }));
  if (foto) {
    formulario.append('foto', foto, 'foto.jpg');
  }
  const dto = await peticionMultipart<IncidenteDto>('/api/v1/incidentes', formulario, token);
  return mapDtoToIncident(dto);
}

/** Confirmar (HU-12) o marcar «ya no existe» (HU-13). */
export async function votarIncidenteApi(id: string, tipo: TipoVoto, token: string): Promise<Incident> {
  const dto = await peticionApi<IncidenteDto>({
    path: `/api/v1/incidentes/${id}/votos`, method: 'POST', body: { tipo }, token,
  });
  return mapDtoToIncident(dto);
}

export function confirmarIncidenteApi(id: string, token: string): Promise<Incident> {
  return votarIncidenteApi(id, 'CONFIRMAR', token);
}

export function resolverIncidenteApi(id: string, token: string): Promise<Incident> {
  return votarIncidenteApi(id, 'YA_NO_EXISTE', token);
}

/** Reporta un incidente falso, duplicado u ofensivo (HU-14). */
export async function denunciarIncidenteApi(id: string, motivo: string, comentario: string | undefined,
                                            token: string): Promise<Incident> {
  const dto = await peticionApi<IncidenteDto>({
    path: `/api/v1/incidentes/${id}/reportes-abuso`, method: 'POST', body: { motivo, comentario }, token,
  });
  return mapDtoToIncident(dto);
}

export function normalizarEstado(estado?: string): IncidentStatus {
  switch ((estado ?? '').toUpperCase()) {
    case 'EN_DISPUTA': return 'DISPUTED';
    case 'CONFIRMADO': return 'CONFIRMED';
    case 'INVALIDO': return 'INVALID';
    case 'RESUELTO': return 'RESOLVED';
    case 'EXPIRADO': return 'EXPIRED';
    default: return 'PENDING';
  }
}

/** Forma del incidente en la API (ms-incidentes y el campo «incidentes» de ms-rutas). */
export interface IncidenteDto {
  id: string;
  categoria?: { codigo: string; nombre: string; icono?: string } | null;
  titulo?: string;
  descripcion?: string;
  ubicacionTexto?: string;
  distrito?: string | null;
  latitud: number;
  longitud: number;
  fotoUrl?: string | null;
  estado?: string;
  confirmaciones?: number;
  marcasYaNoExiste?: number;
  votosRequeridos?: number;
  minutosRestantes?: number;
  antiguedadMinutos?: number;
  fechaCreacion?: string;
  miVoto?: TipoVoto | null;
  reportadoPorMi?: boolean;
  esMio?: boolean;
}

export function mapDtoToIncident(dto: IncidenteDto): Incident {
  return {
    id: String(dto.id),
    category: (dto.categoria?.codigo ?? 'otro').toLowerCase(),
    categoryName: dto.categoria?.nombre ?? 'Otro',
    categoryIcon: dto.categoria?.icono,
    title: dto.titulo ?? 'Incidente vial',
    description: dto.descripcion ?? '',
    locationName: dto.ubicacionTexto ?? 'Lima',
    district: dto.distrito ?? undefined,
    lat: dto.latitud,
    lng: dto.longitud,
    votesConfirm: dto.confirmaciones ?? 1,
    votesReject: dto.marcasYaNoExiste ?? 0,
    requiredVotes: dto.votosRequeridos ?? 3,
    status: normalizarEstado(dto.estado),
    imageUrl: dto.fotoUrl ?? undefined,
    createdAt: dto.fechaCreacion
      ? new Date(dto.fechaCreacion).toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' })
      : 'Reciente',
    ageMinutes: dto.antiguedadMinutos ?? 0,
    expiresInMinutes: dto.minutosRestantes ?? 0,
    myVote: dto.miVoto ?? null,
    reportedByMe: dto.reportadoPorMi ?? false,
    isMine: dto.esMio ?? false,
  };
}

/** «hace 5 min», «hace 2 h» (HU-09: antigüedad del incidente). */
export function antiguedadTexto(minutos: number): string {
  if (minutos < 1) return 'hace un momento';
  if (minutos < 60) return `hace ${minutos} min`;
  const horas = Math.floor(minutos / 60);
  return horas < 24 ? `hace ${horas} h` : `hace ${Math.floor(horas / 24)} d`;
}
