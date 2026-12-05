import React, { useState, useEffect } from 'react';
import { actualizarNombreApi, eliminarCuentaApi, obtenerPerfilCompleto } from '../services/auth';
import { cambiarAlertasRutaApi, eliminarRutaGuardadaApi, listarRutasGuardadasApi } from '../services/rutas';
import type { PerfilUsuario } from '../types/sesion';
import type { RutaGuardada, RutaPlanificada } from '../types/rutas';
import { useSesion } from '../hooks/useSesion';

interface PerfilProps {
  onVolverAlMapa: () => void;
  onLogout?: () => void;
  showNotification?: (msg: string) => void;
  /** HU-16: abre una ruta guardada en el mapa sin recalcularla. */
  onAbrirRuta?: (ruta: RutaPlanificada) => void;
}

/** Perfil con reputación e historial (HU-04), rutas guardadas (HU-16) y eliminación de cuenta (RNF-10). */
export const Perfil: React.FC<PerfilProps> = ({ onVolverAlMapa, onLogout, showNotification, onAbrirRuta }) => {
  const { token, usuario } = useSesion();
  const [perfil, setPerfil] = useState<PerfilUsuario | null>(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [editandoNombre, setEditandoNombre] = useState(false);
  const [nombre, setNombre] = useState('');
  const [rutas, setRutas] = useState<RutaGuardada[]>([]);
  const [confirmarEliminacion, setConfirmarEliminacion] = useState(false);

  useEffect(() => {
    if (!token) return;
    setCargando(true);
    setError(null);
    obtenerPerfilCompleto(token)
      .then((datos) => { setPerfil(datos); setNombre(datos.nombre); })
      .catch((err) => setError(err.message || 'No se pudo cargar tu perfil.'))
      .finally(() => setCargando(false));
    listarRutasGuardadasApi(token).then(setRutas).catch(() => setRutas([]));
  }, [token]);

  const guardarNombre = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!token || !nombre.trim()) return;
    try {
      const actualizado = await actualizarNombreApi(nombre.trim(), token);
      setPerfil(prev => (prev ? { ...prev, nombre: actualizado.nombre } : prev));
      setEditandoNombre(false);
      showNotification?.('Nombre actualizado');
    } catch (err: any) {
      showNotification?.(err.message || 'No se pudo actualizar el nombre');
    }
  };

  const eliminarRuta = async (id: string) => {
    if (!token) return;
    try {
      await eliminarRutaGuardadaApi(id, token);
      setRutas(prev => prev.filter(r => r.id !== id));
    } catch (err: any) {
      showNotification?.(err.message || 'No se pudo eliminar la ruta');
    }
  };

  const cambiarAlertas = async (ruta: RutaGuardada) => {
    if (!token) return;
    try {
      const actualizada = await cambiarAlertasRutaApi(ruta.id, !ruta.alertasActivas, token);
      setRutas(prev => prev.map(r => (r.id === ruta.id ? actualizada : r)));
    } catch (err: any) {
      showNotification?.(err.message || 'No se pudo cambiar la alerta');
    }
  };

  const eliminarCuenta = async () => {
    if (!token) return;
    try {
      await eliminarCuentaApi(token);
      showNotification?.('Tu cuenta y tus datos personales fueron eliminados.');
      onLogout?.();
    } catch (err: any) {
      showNotification?.(err.message || 'No se pudo eliminar la cuenta');
    }
  };

  if (cargando) {
    return (
      <div className="w-full min-h-[calc(100vh-4rem)] flex items-center justify-center bg-background">
        <div className="flex items-center gap-2 text-primary font-label-md text-xs">
          <span className="w-4 h-4 border-2 border-primary border-t-transparent rounded-full animate-spin"></span>
          <span>Cargando perfil...</span>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="w-full min-h-[calc(100vh-4rem)] flex flex-col items-center justify-center gap-3 bg-background p-6">
        <p role="alert" className="text-sm text-error">{error}</p>
        <button onClick={onVolverAlMapa} className="px-4 py-1.5 bg-primary text-on-primary rounded-full text-xs">Ir al mapa</button>
      </div>
    );
  }

  const reputacion = perfil?.reputacion ?? 0;

  return (
    <div className="w-full min-h-[calc(100vh-4rem)] bg-background p-4 sm:p-6 md:p-8 flex justify-center">
      <div className="max-w-2xl w-full space-y-4">
        
        {/* Profile Card */}
        <div className="bg-surface-container-lowest rounded-2xl p-6 shadow-sm border border-outline-variant/30 flex flex-col sm:flex-row items-center sm:items-start gap-4">
          <div className="w-16 h-16 rounded-full bg-primary/10 text-primary flex items-center justify-center shrink-0">
            <span className="material-symbols-outlined text-3xl">directions_bike</span>
          </div>

          <div className="flex-1 text-center sm:text-left">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
              <div>
                {editandoNombre ? (
                  <form onSubmit={guardarNombre} className="flex gap-2 items-center">
                    <label htmlFor="nombre-perfil" className="sr-only">Nombre visible</label>
                    <input id="nombre-perfil" value={nombre} maxLength={120} required
                      onChange={(e) => setNombre(e.target.value)}
                      className="h-9 px-3 bg-surface-container-low rounded-full text-sm outline-none focus:ring-2 focus:ring-primary" />
                    <button type="submit" className="h-9 px-3 bg-primary text-on-primary rounded-full text-xs font-bold">Guardar</button>
                    <button type="button" onClick={() => setEditandoNombre(false)} className="h-9 px-3 bg-surface-container rounded-full text-xs">Cancelar</button>
                  </form>
                ) : (
                  <h1 className="font-headline-sm text-xl font-bold text-on-surface flex items-center gap-2 justify-center sm:justify-start">
                    {perfil?.nombre || usuario?.nombre || 'Ciclista'}
                    <button type="button" onClick={() => setEditandoNombre(true)} aria-label="Editar nombre visible"
                      className="text-primary hover:bg-surface-container rounded-full p-1">
                      <span className="material-symbols-outlined text-[16px]">edit</span>
                    </button>
                  </h1>
                )}
                <p className="font-body-sm text-xs text-on-surface-variant">
                  {perfil?.correo || usuario?.correo}
                </p>
              </div>
            </div>

            {/* Reputation Telemetry */}
            <div className="grid grid-cols-2 gap-3 mt-4 pt-4 border-t border-surface-container">
              <div className="bg-surface-container-low rounded-xl p-3 text-center">
                <div className="flex items-center justify-center gap-1 text-primary mb-0.5">
                  <span className="material-symbols-outlined text-[16px]">stars</span>
                  <span className="font-label-sm text-[11px] font-bold">REPUTACIÓN</span>
                </div>
                <span className="font-metric-val text-2xl font-bold text-on-surface">
                  {reputacion}
                </span>
                <p className="font-body-sm text-[10px] text-on-surface-variant">Máx. 20 pts</p>
              </div>

              <div className="bg-surface-container-low rounded-xl p-3 text-center">
                <div className="flex items-center justify-center gap-1 text-secondary mb-0.5">
                  <span className="material-symbols-outlined text-[16px]">report</span>
                  <span className="font-label-sm text-[11px] font-bold">REPORTES</span>
                </div>
                <span className="font-metric-val text-2xl font-bold text-on-surface">
                  {perfil?.totalReportes ?? (perfil?.historialReportes?.length || 0)}
                </span>
                <p className="font-body-sm text-[10px] text-on-surface-variant">Aportes a la red</p>
              </div>
            </div>
          </div>
        </div>

        {/* Report History */}
        <div className="bg-surface-container-lowest rounded-2xl p-6 shadow-sm border border-outline-variant/30">
          <div className="flex items-center justify-between mb-4">
            <h2 className="font-headline-sm text-sm font-bold text-on-surface flex items-center gap-1.5">
              <span className="material-symbols-outlined text-[18px] text-primary">history</span>
              <span>Historial de Reportes</span>
            </h2>
            <span className="font-label-sm text-xs text-on-surface-variant">
              {perfil?.historialReportes?.length || 0} reportes
            </span>
          </div>

          {!perfil?.historialReportes || perfil.historialReportes.length === 0 ? (
            <div className="p-6 text-center text-on-surface-variant bg-surface-container-low rounded-xl">
              <span className="material-symbols-outlined text-3xl mb-1 text-outline">verified_user</span>
              <p className="font-body-sm text-xs">No has reportado incidentes aún.</p>
              <button
                onClick={onVolverAlMapa}
                className="mt-3 px-4 py-1.5 bg-primary text-on-primary rounded-full font-label-md text-xs cursor-pointer hover:bg-primary-container transition-colors"
              >
                Ir al Mapa
              </button>
            </div>
          ) : (
            <div className="divide-y divide-surface-container">
              {perfil.historialReportes.map((rep) => (
                <div key={rep.id} className="py-3 flex items-center justify-between gap-2">
                  <div className="min-w-0">
                    <p className="font-label-md text-xs font-semibold text-on-surface truncate">
                      {rep.title}
                    </p>
                    <p className="font-body-sm text-[11px] text-on-surface-variant truncate">
                      {rep.locationName}
                    </p>
                  </div>
                  <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-bold shrink-0 ${
                    rep.status === 'CONFIRMED'
                      ? 'bg-primary/10 text-primary'
                      : rep.status === 'RESOLVED'
                      ? 'bg-surface-container text-outline'
                      : rep.status === 'INVALID'
                      ? 'bg-error/10 text-error'
                      : rep.status === 'DISPUTED'
                      ? 'bg-secondary/10 text-secondary'
                      : 'bg-amber-500/10 text-amber-700'
                  }`}>
                    {rep.status === 'CONFIRMED' ? 'Confirmado' : rep.status === 'RESOLVED' ? 'Resuelto' : rep.status === 'INVALID' ? 'Inválido' : rep.status === 'DISPUTED' ? 'En disputa' : rep.status === 'EXPIRED' ? 'Expirado' : 'Pendiente'}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Rutas guardadas (HU-16) y alertas por correo (HU-17) */}
        <div className="bg-surface-container-lowest rounded-2xl p-6 shadow-sm border border-outline-variant/30">
          <h2 className="font-headline-sm text-sm font-bold text-on-surface flex items-center gap-1.5 mb-4">
            <span className="material-symbols-outlined text-[18px] text-primary">bookmark</span>
            <span>Rutas guardadas</span>
          </h2>
          {rutas.length === 0 ? (
            <p className="text-xs text-on-surface-variant">Guarda una ruta desde el planificador para recibir alertas.</p>
          ) : (
            <ul className="divide-y divide-surface-container">
              {rutas.map((ruta) => (
                <li key={ruta.id} className="py-3 flex flex-wrap items-center justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-on-surface truncate">{ruta.nombre}</p>
                    <p className="text-[11px] text-on-surface-variant truncate">
                      {ruta.origenNombre} → {ruta.destinoNombre} · {ruta.distanciaKm} km
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <label className="flex items-center gap-1 text-[11px] text-on-surface-variant cursor-pointer">
                      <input type="checkbox" checked={Boolean(ruta.alertasActivas)} onChange={() => cambiarAlertas(ruta)} />
                      Alertas por correo
                    </label>
                    {onAbrirRuta && (
                      <button type="button" onClick={() => onAbrirRuta({
                        distanciaKm: ruta.distanciaKm, duracionMin: ruta.duracionMin, puntos: ruta.puntos,
                        origenNombre: ruta.origenNombre, destinoNombre: ruta.destinoNombre,
                      })} className="px-2.5 py-1 bg-surface-container rounded-full text-[11px] text-primary font-semibold">
                        Abrir
                      </button>
                    )}
                    <button type="button" onClick={() => eliminarRuta(ruta.id)}
                      className="px-2.5 py-1 bg-surface-container rounded-full text-[11px] text-error font-semibold">
                      Eliminar
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>

        {/* Eliminación de la cuenta (RNF-10, Ley N.° 29733) */}
        <div className="bg-surface-container-lowest rounded-2xl p-6 shadow-sm border border-error/30">
          <h2 className="text-sm font-bold text-error mb-2">Eliminar mi cuenta</h2>
          <p className="text-xs text-on-surface-variant mb-3">
            Se borran tu cuenta, tu correo y tus rutas guardadas. Tus reportes quedan en el mapa sin datos personales.
          </p>
          {confirmarEliminacion ? (
            <div className="flex gap-2">
              <button type="button" onClick={eliminarCuenta} className="px-4 py-1.5 bg-error text-white rounded-full text-xs font-bold">
                Sí, eliminar definitivamente
              </button>
              <button type="button" onClick={() => setConfirmarEliminacion(false)} className="px-4 py-1.5 bg-surface-container rounded-full text-xs">
                Cancelar
              </button>
            </div>
          ) : (
            <button type="button" onClick={() => setConfirmarEliminacion(true)}
              className="px-4 py-1.5 bg-surface-container text-error rounded-full text-xs font-semibold">
              Eliminar cuenta
            </button>
          )}
        </div>

      </div>
    </div>
  );
};

export default Perfil;
