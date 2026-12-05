import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { Perfil } from './Perfil';
import * as apiModule from '../services/api';
import * as authService from '../services/auth';

const mockUsuario = {
  id: 'usr-1',
  correo: 'pedro@correo.com',
  nombre: 'Pedro Ciclista',
  rol: 'CICLISTA',
  estado: 'ACTIVO',
  reputacion: 20,
};

const mockSesion = {
  token: 'fake-jwt-token',
  usuario: mockUsuario,
};

vi.mock('../services/api', () => ({
  peticionApi: vi.fn(),
  peticionMultipart: vi.fn(),
  ApiError: class ApiError extends Error {},
}));

vi.mock('../context/SesionContext', () => ({
  useSesion: () => mockSesion,
}));

vi.mock('../hooks/useSesion', () => ({
  useSesion: () => mockSesion,
}));

describe('Perfil (HU-04)', () => {
  // La SPA compone el perfil: ms-usuarios (/api/v1/usuarios/me) + ms-incidentes (/api/v1/incidentes/mios)
  const usuarioBackend = {
    id: 'usr-1',
    correo: 'pedro@correo.com',
    nombre: 'Pedro Ciclista',
    rol: 'CICLISTA',
    estado: 'ACTIVO',
    reputacion: 18,
    fechaRegistro: '2026-11-20T10:00:00Z',
  };
  const reportesBackend = [
    {
      id: 'inc-100',
      categoria: { codigo: 'BACHE', nombre: 'Bache' },
      titulo: 'Bache peligroso en ciclo vía',
      descripcion: 'Hondo',
      ubicacionTexto: 'Av. Revolución con Central',
      latitud: -12.2,
      longitud: -76.9,
      confirmaciones: 3,
      votosRequeridos: 3,
      estado: 'CONFIRMADO',
      fechaCreacion: '2026-11-20T10:00:00Z',
      minutosRestantes: 50,
      esMio: true,
    },
  ];

  const responder = ({ path }: { path: string }) => {
    if (path === '/api/v1/usuarios/me') return Promise.resolve(usuarioBackend);
    if (path === '/api/v1/incidentes/mios') return Promise.resolve(reportesBackend);
    if (path === '/api/v1/rutas-guardadas') return Promise.resolve([]);
    return Promise.reject(new Error('ruta inesperada ' + path));
  };

  beforeEach(() => {
    vi.mocked(apiModule.peticionApi).mockReset();
  });

  it('compone el perfil con ms-usuarios y el historial de ms-incidentes', async () => {
    vi.mocked(apiModule.peticionApi).mockImplementation(responder as any);

    const perfil = await authService.obtenerPerfilCompleto('test-token');
    expect(perfil.reputacion).toBe(18);
    expect(perfil.totalReportes).toBe(1);
    expect(perfil.historialReportes[0].title).toBe('Bache peligroso en ciclo vía');
    expect(perfil.historialReportes[0].locationName).toBe('Av. Revolución con Central');
    expect(perfil.historialReportes[0].status).toBe('CONFIRMED');
  });

  it('renderiza el perfil, la reputación y los reportes', async () => {
    vi.mocked(apiModule.peticionApi).mockImplementation(responder as any);

    render(
      <Perfil
        onVolverAlMapa={vi.fn()}
        onLogout={vi.fn()}
        showNotification={vi.fn()}
      />
    );

    await waitFor(() => {
      expect(screen.getByText('Pedro Ciclista')).toBeInTheDocument();
      expect(screen.getByText('18')).toBeInTheDocument();
    });

    expect(screen.getByText('Bache peligroso en ciclo vía')).toBeInTheDocument();
    expect(screen.getByText('Av. Revolución con Central')).toBeInTheDocument();
    expect(screen.getByText('Confirmado')).toBeInTheDocument();
  });
});
