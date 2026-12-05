import { describe, it, expect, vi, afterEach } from 'vitest';
import { fetchIncidentesActivos, mapDtoToIncident, votarIncidenteApi, denunciarIncidenteApi } from './incidenteService';

describe('incidenteService', () => {
  const originalFetch = globalThis.fetch;

  afterEach(() => {
    globalThis.fetch = originalFetch;
    vi.restoreAllMocks();
  });

  it('pide los incidentes vigentes al API Gateway (/api/v1/incidentes) y normaliza los estados (HU-10)', async () => {
    const respuesta = [
      { id: '1', estado: 'PENDIENTE', categoria: { codigo: 'BACHE', nombre: 'Bache' }, latitud: -12.1, longitud: -77 },
      { id: '2', estado: 'EN_DISPUTA', categoria: { codigo: 'OBRAS', nombre: 'Obra' }, latitud: -12.1, longitud: -77 },
      { id: '3', estado: 'CONFIRMADO', categoria: { codigo: 'BLOQUEO', nombre: 'Bloqueo' }, latitud: -12.1, longitud: -77 },
    ];
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => respuesta } as any);
    globalThis.fetch = fetchMock;

    const incidentes = await fetchIncidentesActivos('tok');

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/incidentes$/);
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer tok');
    expect(incidentes.map(i => i.status)).toEqual(['PENDING', 'DISPUTED', 'CONFIRMED']);
    expect(incidentes[0].category).toBe('bache');
    expect(incidentes[1].categoryName).toBe('Obra');
  });

  it('mapea el voto del usuario y no expone datos del autor (R5)', () => {
    const incidente = mapDtoToIncident({
      id: 'a', latitud: -12, longitud: -77, estado: 'PENDIENTE', confirmaciones: 2, marcasYaNoExiste: 1,
      votosRequeridos: 3, miVoto: 'CONFIRMAR', esMio: false, antiguedadMinutos: 12,
    });
    expect(incidente.myVote).toBe('CONFIRMAR');
    expect(incidente.votesConfirm).toBe(2);
    expect(incidente.votesReject).toBe(1);
    expect(incidente).not.toHaveProperty('authorName');
  });

  it('envía el voto como POST /votos con el tipo (HU-12)', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true, status: 200,
      json: async () => ({ id: 'x', latitud: -12, longitud: -77, estado: 'CONFIRMADO', confirmaciones: 3 }),
    } as any);
    globalThis.fetch = fetchMock;

    const actualizado = await votarIncidenteApi('x', 'CONFIRMAR', 'tok');

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/incidentes\/x\/votos$/);
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ tipo: 'CONFIRMAR' });
    expect(actualizado.status).toBe('CONFIRMED');
  });

  it('denunciarIncidenteApi rechaza con el mensaje del servidor (HU-14)', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false,
      status: 409,
      json: async () => ({ mensaje: 'Ya reportaste este incidente.' }),
    } as any);

    await expect(denunciarIncidenteApi('inc-123', 'DUPLICADO', 'Comentario', 'tok'))
      .rejects.toThrow('Ya reportaste este incidente.');
  });
});
