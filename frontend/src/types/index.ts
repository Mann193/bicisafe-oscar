/** Código de categoría en minúsculas (bache, obras, bloqueo, iluminacion, otro u otra creada por el administrador). */
export type IncidentCategory = string;

export type IncidentStatus = 'PENDING' | 'DISPUTED' | 'CONFIRMED' | 'INVALID' | 'RESOLVED' | 'EXPIRED';

export type TipoVoto = 'CONFIRMAR' | 'YA_NO_EXISTE';

/**
 * Incidente tal como lo muestra la SPA. La vista pública no incluye datos del autor
 * (Ley N.° 29733, R5): solo se sabe si el incidente es del usuario que consulta.
 */
export interface Incident {
  id: string;
  category: IncidentCategory;
  categoryName: string;
  categoryIcon?: string;
  title: string;
  description: string;
  locationName: string;
  district?: string;
  lat: number;
  lng: number;
  /** Confirmaciones (incluye la del autor). */
  votesConfirm: number;
  /** Marcas «ya no existe». */
  votesReject: number;
  requiredVotes: number;
  status: IncidentStatus;
  imageUrl?: string;
  createdAt: string;
  ageMinutes: number;
  expiresInMinutes: number;
  /** Voto del usuario autenticado sobre este incidente (null si no votó). */
  myVote?: TipoVoto | null;
  reportedByMe?: boolean;
  isMine?: boolean;
}

/** Categoría ofrecida en el formulario de reporte (HU-11, HU-19). */
export interface CategoriaIncidente {
  id: string;
  codigo: string;
  nombre: string;
  icono: string;
  vigenciaMinutos: number;
  activa: boolean;
}

export interface CycleWay {
  id: string;
  name: string;
  type: 'segregada' | 'vias30';
  coordinates: [number, number][];
  distanceKm: number;
  surface: string;
  safetyScore?: number;
}

export interface PlannedRoute {
  originName: string;
  destName: string;
  originCoords: [number, number];
  destCoords: [number, number];
  path: [number, number][];
  distanceKm: number;
  estimatedMinutes: number;
  elevationGainMeters: number;
  safetyPercentage: number;
  surfaceType: string;
  trafficLevel: 'Bajo' | 'Moderado' | 'Alto';
}
