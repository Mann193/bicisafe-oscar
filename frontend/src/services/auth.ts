/**
 * Acceso a ms-usuarios a través del API Gateway (/api/v1/auth y /api/v1/usuarios).
 * Los componentes nunca llaman a fetch directamente.
 */
import { peticionApi } from './api';
import { fetchMisIncidentes } from './incidenteService';
import type {
  DatosLogin,
  DatosRecuperarPassword,
  DatosRegistro,
  DatosRestablecerPassword,
  PerfilUsuario,
  RespuestaLogin,
  RespuestaMensaje,
  RespuestaRegistro,
  UsuarioSesion,
} from '../types/sesion';

interface UsuarioBackend extends UsuarioSesion {
  fechaRegistro: string;
}

export function registrar(datos: DatosRegistro): Promise<RespuestaRegistro> {
  return peticionApi<RespuestaRegistro>({ path: '/api/v1/auth/registro', method: 'POST', body: datos });
}

export function verificarCorreo(token: string): Promise<RespuestaMensaje> {
  return peticionApi<RespuestaMensaje>({ path: `/api/v1/auth/verificar?token=${encodeURIComponent(token)}` });
}

export function solicitarRecuperacionPassword(datos: DatosRecuperarPassword): Promise<RespuestaMensaje> {
  return peticionApi<RespuestaMensaje>({ path: '/api/v1/auth/recuperar-password', method: 'POST', body: datos });
}

export function restablecerPassword(datos: DatosRestablecerPassword): Promise<RespuestaMensaje> {
  return peticionApi<RespuestaMensaje>({ path: '/api/v1/auth/restablecer-password', method: 'POST', body: datos });
}

export function iniciarSesion(datos: DatosLogin): Promise<RespuestaLogin> {
  return peticionApi<RespuestaLogin>({ path: '/api/v1/auth/login', method: 'POST', body: datos });
}

export function obtenerPerfil(token: string): Promise<UsuarioSesion> {
  return peticionApi<UsuarioSesion>({ path: '/api/v1/usuarios/me', token });
}

/**
 * Perfil con reputación (ms-usuarios) e historial de reportes (ms-incidentes), HU-04.
 * La SPA compone las dos respuestas: los servicios no se llaman entre sí para esto.
 */
export async function obtenerPerfilCompleto(token: string): Promise<PerfilUsuario> {
  const [usuario, reportes] = await Promise.all([
    peticionApi<UsuarioBackend>({ path: '/api/v1/usuarios/me', token }),
    fetchMisIncidentes(token).catch(() => []),
  ]);
  return {
    id: usuario.id,
    correo: usuario.correo,
    nombre: usuario.nombre,
    rol: usuario.rol,
    reputacion: usuario.reputacion ?? 0,
    totalReportes: reportes.length,
    fechaRegistro: usuario.fechaRegistro,
    historialReportes: reportes,
  };
}

/** Edita el nombre visible (HU-04). */
export function actualizarNombreApi(nombre: string, token: string): Promise<UsuarioSesion> {
  return peticionApi<UsuarioSesion>({ path: '/api/v1/usuarios/me', method: 'PUT', body: { nombre }, token });
}

/** Elimina la cuenta y sus datos personales (RNF-10). */
export function eliminarCuentaApi(token: string): Promise<RespuestaMensaje> {
  return peticionApi<RespuestaMensaje>({ path: '/api/v1/usuarios/me', method: 'DELETE', token });
}

/** La sesión es sin estado: el cierre real es descartar el token en la SPA. */
export function cerrarSesionApi(token?: string): Promise<RespuestaMensaje> {
  return peticionApi<RespuestaMensaje>({ path: '/api/v1/auth/logout', method: 'POST', token });
}
