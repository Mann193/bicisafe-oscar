import React, { useCallback, useEffect, useState } from 'react';
import { useSesion } from '../hooks/useSesion';
import type { CategoriaIncidente } from '../types';
import {
  actualizarCategoria,
  actualizarParametro,
  CambioParametro,
  Conteo,
  crearCategoria,
  DatosCategoria,
  estadisticasIncidentes,
  EstadisticasIncidentes,
  estadisticasUsuarios,
  EstadisticasUsuarios,
  historialParametros,
  listarCategoriasAdmin,
  listarParametros,
  Parametro,
} from '../services/admin';

interface PanelAdminProps {
  showNotification: (mensaje: string) => void;
}

type Pestana = 'parametros' | 'categorias' | 'estadisticas';

const hoy = () => new Date().toISOString().slice(0, 10);
const haceDias = (dias: number) => new Date(Date.now() - dias * 86_400_000).toISOString().slice(0, 10);

const CATEGORIA_VACIA: DatosCategoria = { codigo: '', nombre: '', icono: 'warning', vigenciaMinutos: 120, activa: true };

/** Panel del administrador técnico (E5): parámetros (HU-18), categorías (HU-19) y estadísticas (HU-20). */
export const PanelAdmin: React.FC<PanelAdminProps> = ({ showNotification }) => {
  const { token } = useSesion();
  const [pestana, setPestana] = useState<Pestana>('parametros');

  if (!token) return null;

  return (
    <div className="w-full max-w-5xl mx-auto p-4 sm:p-6 space-y-4">
      <h1 className="text-2xl font-bold text-on-surface">Administración</h1>
      <div role="tablist" className="flex gap-2">
        {(['parametros', 'categorias', 'estadisticas'] as Pestana[]).map((p) => (
          <button key={p} role="tab" aria-selected={pestana === p} onClick={() => setPestana(p)}
            className={`px-4 h-9 rounded-full text-xs font-semibold cursor-pointer ${
              pestana === p ? 'bg-primary text-on-primary' : 'bg-surface-container text-on-surface'}`}>
            {p === 'parametros' ? 'Parámetros' : p === 'categorias' ? 'Categorías' : 'Estadísticas'}
          </button>
        ))}
      </div>
      {pestana === 'parametros' && <Parametros token={token} notificar={showNotification} />}
      {pestana === 'categorias' && <Categorias token={token} notificar={showNotification} />}
      {pestana === 'estadisticas' && <Estadisticas token={token} notificar={showNotification} />}
    </div>
  );
};

const Tarjeta: React.FC<{ titulo: string; children: React.ReactNode }> = ({ titulo, children }) => (
  <section className="bg-surface-container-lowest rounded-2xl p-5 shadow-sm border border-outline-variant/30">
    <h2 className="text-sm font-bold text-on-surface mb-3">{titulo}</h2>
    {children}
  </section>
);

const Parametros: React.FC<{ token: string; notificar: (m: string) => void }> = ({ token, notificar }) => {
  const [parametros, setParametros] = useState<Parametro[]>([]);
  const [valores, setValores] = useState<Record<string, number>>({});
  const [historial, setHistorial] = useState<CambioParametro[]>([]);

  const cargar = useCallback(() => {
    listarParametros(token).then((lista) => {
      setParametros(lista);
      setValores(Object.fromEntries(lista.map(p => [p.clave, p.valor])));
    }).catch((e) => notificar(e.message));
    historialParametros(token).then(setHistorial).catch(() => setHistorial([]));
  }, [token, notificar]);

  useEffect(cargar, [cargar]);

  const guardar = async (clave: string) => {
    try {
      await actualizarParametro(clave, valores[clave], token);
      notificar('Parámetro actualizado: se aplica de inmediato');
      cargar();
    } catch (e: any) {
      notificar(e.message);
    }
  };

  return (
    <>
      <Tarjeta titulo="Parámetros comunitarios (HU-18)">
        <table className="w-full text-xs">
          <thead><tr className="text-left text-outline"><th className="py-1">Parámetro</th><th>Valor</th><th>Rango</th><th /></tr></thead>
          <tbody>
            {parametros.map((p) => (
              <tr key={p.clave} className="border-t border-surface-container">
                <td className="py-2 pr-2"><span className="font-semibold">{p.descripcion}</span><br /><code className="text-outline">{p.clave}</code></td>
                <td>
                  <label className="sr-only" htmlFor={`param-${p.clave}`}>{p.descripcion}</label>
                  <input id={`param-${p.clave}`} type="number" min={p.valorMinimo} max={p.valorMaximo}
                    value={valores[p.clave] ?? p.valor}
                    onChange={(e) => setValores(v => ({ ...v, [p.clave]: Number(e.target.value) }))}
                    className="w-20 h-8 px-2 rounded-lg bg-surface-container-low" />
                </td>
                <td className="text-outline">{p.valorMinimo}–{p.valorMaximo}</td>
                <td>
                  <button type="button" disabled={valores[p.clave] === p.valor} onClick={() => guardar(p.clave)}
                    className="px-3 h-8 rounded-full bg-primary text-on-primary text-[11px] font-semibold disabled:opacity-40 cursor-pointer">
                    Guardar
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </Tarjeta>
      <Tarjeta titulo="Últimos cambios (usuario y fecha)">
        {historial.length === 0 ? <p className="text-xs text-outline">Sin cambios registrados.</p> : (
          <ul className="text-xs space-y-1">
            {historial.map((c, i) => (
              <li key={i}>
                <code>{c.clave}</code>: {c.valorAnterior} → {c.valorNuevo} · {new Date(c.fecha).toLocaleString('es-PE')} · usuario {c.usuarioId.slice(0, 8)}
              </li>
            ))}
          </ul>
        )}
      </Tarjeta>
    </>
  );
};

const Categorias: React.FC<{ token: string; notificar: (m: string) => void }> = ({ token, notificar }) => {
  const [categorias, setCategorias] = useState<CategoriaIncidente[]>([]);
  const [editando, setEditando] = useState<string | null>(null);
  const [form, setForm] = useState<DatosCategoria>(CATEGORIA_VACIA);

  const cargar = useCallback(() => {
    listarCategoriasAdmin(token).then(setCategorias).catch((e) => notificar(e.message));
  }, [token, notificar]);

  useEffect(cargar, [cargar]);

  const enviar = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      if (editando) {
        await actualizarCategoria(editando, form, token);
      } else {
        await crearCategoria({ ...form, codigo: form.codigo.toUpperCase() }, token);
      }
      notificar('Categoría guardada');
      setEditando(null);
      setForm(CATEGORIA_VACIA);
      cargar();
    } catch (err: any) {
      notificar(err.message);
    }
  };

  const campo = 'h-9 px-3 rounded-lg bg-surface-container-low text-xs';

  return (
    <>
      <Tarjeta titulo={editando ? 'Editar categoría' : 'Nueva categoría (HU-19)'}>
        <form onSubmit={enviar} className="grid grid-cols-2 sm:grid-cols-6 gap-2 items-end text-xs">
          <label className="flex flex-col gap-1">Código
            <input required disabled={Boolean(editando)} value={form.codigo} pattern="[A-Za-z_]{3,30}"
              onChange={(e) => setForm({ ...form, codigo: e.target.value })} className={campo} />
          </label>
          <label className="flex flex-col gap-1">Nombre
            <input required value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })} className={campo} />
          </label>
          <label className="flex flex-col gap-1">Icono
            <input required value={form.icono} onChange={(e) => setForm({ ...form, icono: e.target.value })} className={campo} />
          </label>
          <label className="flex flex-col gap-1">Vigencia (min)
            <input type="number" min={15} max={10080} required value={form.vigenciaMinutos}
              onChange={(e) => setForm({ ...form, vigenciaMinutos: Number(e.target.value) })} className={campo} />
          </label>
          <label className="flex items-center gap-1 h-9">
            <input type="checkbox" checked={form.activa} onChange={(e) => setForm({ ...form, activa: e.target.checked })} />
            Activa
          </label>
          <div className="flex gap-1">
            <button type="submit" className="h-9 px-3 rounded-full bg-primary text-on-primary font-semibold cursor-pointer">Guardar</button>
            {editando && (
              <button type="button" onClick={() => { setEditando(null); setForm(CATEGORIA_VACIA); }}
                className="h-9 px-3 rounded-full bg-surface-container cursor-pointer">Cancelar</button>
            )}
          </div>
        </form>
      </Tarjeta>
      <Tarjeta titulo="Catálogo">
        <table className="w-full text-xs">
          <thead><tr className="text-left text-outline"><th className="py-1">Código</th><th>Nombre</th><th>Icono</th><th>Vigencia</th><th>Estado</th><th /></tr></thead>
          <tbody>
            {categorias.map((c) => (
              <tr key={c.id} className="border-t border-surface-container">
                <td className="py-2"><code>{c.codigo}</code></td>
                <td>{c.nombre}</td>
                <td>{c.icono}</td>
                <td>{c.vigenciaMinutos} min</td>
                <td>{c.activa ? 'Activa' : 'Desactivada'}</td>
                <td>
                  <button type="button" onClick={() => { setEditando(c.id); setForm({ codigo: c.codigo, nombre: c.nombre, icono: c.icono, vigenciaMinutos: c.vigenciaMinutos, activa: c.activa }); }}
                    className="px-3 h-7 rounded-full bg-surface-container text-primary font-semibold cursor-pointer">Editar</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </Tarjeta>
    </>
  );
};

const Barras: React.FC<{ titulo: string; datos: Conteo[] }> = ({ titulo, datos }) => {
  const maximo = Math.max(1, ...datos.map(d => d.total));
  return (
    <Tarjeta titulo={titulo}>
      {datos.length === 0 ? <p className="text-xs text-outline">Sin datos en el rango.</p> : (
        <table className="w-full text-xs">
          <tbody>
            {datos.map((d) => (
              <tr key={d.clave}>
                <th scope="row" className="text-left font-medium py-1 pr-2 w-1/3">{d.clave}</th>
                <td className="w-full">
                  <div className="h-4 bg-primary rounded" style={{ width: `${(d.total / maximo) * 100}%`, minWidth: 4 }}
                    aria-hidden="true" />
                </td>
                <td className="pl-2 text-right font-semibold">{d.total}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </Tarjeta>
  );
};

const Estadisticas: React.FC<{ token: string; notificar: (m: string) => void }> = ({ token, notificar }) => {
  const [desde, setDesde] = useState(haceDias(30));
  const [hasta, setHasta] = useState(hoy());
  const [incidentes, setIncidentes] = useState<EstadisticasIncidentes | null>(null);
  const [usuarios, setUsuarios] = useState<EstadisticasUsuarios | null>(null);

  const cargar = useCallback(() => {
    estadisticasIncidentes(desde, hasta, token).then(setIncidentes).catch((e) => notificar(e.message));
    estadisticasUsuarios(token).then(setUsuarios).catch((e) => notificar(e.message));
  }, [desde, hasta, token, notificar]);

  useEffect(cargar, [cargar]);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end gap-2 text-xs">
        <label className="flex flex-col gap-1">Desde
          <input type="date" value={desde} max={hasta} onChange={(e) => setDesde(e.target.value)} className="h-9 px-2 rounded-lg bg-surface-container-low" />
        </label>
        <label className="flex flex-col gap-1">Hasta
          <input type="date" value={hasta} min={desde} onChange={(e) => setHasta(e.target.value)} className="h-9 px-2 rounded-lg bg-surface-container-low" />
        </label>
        {incidentes && <p className="ml-2 text-outline">{incidentes.total} incidentes en el rango</p>}
      </div>
      <div className="grid md:grid-cols-2 gap-4">
        <Barras titulo="Incidentes por distrito" datos={incidentes?.porDistrito ?? []} />
        <Barras titulo="Incidentes por categoría" datos={incidentes?.porCategoria ?? []} />
        <Barras titulo="Incidentes por estado" datos={incidentes?.porEstado ?? []} />
        {usuarios && (
          <Tarjeta titulo="Usuarios y reputación">
            <ul className="text-xs space-y-1 mb-3">
              <li>Total: <strong>{usuarios.totalUsuarios}</strong> · activos {usuarios.activos} · pendientes {usuarios.pendientesVerificacion} · bloqueados {usuarios.bloqueados}</li>
              <li>Reputación promedio: <strong>{usuarios.reputacionPromedio}</strong></li>
            </ul>
            <table className="w-full text-xs">
              <tbody>
                {usuarios.distribucionReputacion.map((d) => (
                  <tr key={d.clave}><th scope="row" className="text-left font-medium py-0.5">Reputación {d.clave}</th><td className="text-right">{d.total}</td></tr>
                ))}
              </tbody>
            </table>
          </Tarjeta>
        )}
      </div>
    </div>
  );
};

export default PanelAdmin;
