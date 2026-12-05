import React, { useState } from 'react';
import type { PuntoElevacion } from '../../types/rutas';

interface PerfilElevacionProps {
  perfil?: PuntoElevacion[];
  elevacionGanada?: number;
  elevacionPerdida?: number;
  /** HU-08: al pasar el cursor por el gráfico se resalta el punto en el mapa. */
  onHoverPunto?: (punto: [number, number] | null) => void;
}

/**
 * Gráfico de altitud frente a distancia debajo del planificador (HU-08). Solo dibuja datos
 * reales de OpenRouteService: si la ruta no trae perfil, lo indica en lugar de inventarlo.
 */
export const PerfilElevacion: React.FC<PerfilElevacionProps> = ({
  perfil,
  elevacionGanada,
  elevacionPerdida,
  onHoverPunto,
}) => {
  const [indiceActivo, setIndiceActivo] = useState<number | null>(null);

  if (!perfil || perfil.length < 2) {
    return (
      <div className="w-full bg-surface-container-low rounded-xl p-3 border border-outline-variant/30 text-[11px] text-on-surface-variant">
        Perfil de elevación no disponible para esta ruta.
      </div>
    );
  }

  const elevaciones = perfil.map(p => p.elevacionMetros);
  const minElev = Math.min(...elevaciones);
  const maxElev = Math.max(...elevaciones);
  const rango = Math.max(10, maxElev - minElev);
  const maxDist = perfil[perfil.length - 1].distanciaKm || 1;

  const ancho = 300;
  const alto = 70;
  const margen = 8;
  const x = (p: PuntoElevacion) => (p.distanciaKm / maxDist) * ancho;
  const y = (p: PuntoElevacion) => alto - margen - ((p.elevacionMetros - minElev) / rango) * (alto - margen * 2);

  const linea = `M ${perfil.map(p => `${x(p).toFixed(1)},${y(p).toFixed(1)}`).join(' L ')}`;
  const area = `${linea} L ${ancho},${alto} L 0,${alto} Z`;

  const ganada = Math.round(elevacionGanada ?? 0);
  const perdida = Math.round(elevacionPerdida ?? 0);

  const alMover = (e: React.MouseEvent<SVGSVGElement>) => {
    const caja = e.currentTarget.getBoundingClientRect();
    const distancia = ((e.clientX - caja.left) / caja.width) * maxDist;
    let mejor = 0;
    perfil.forEach((p, i) => {
      if (Math.abs(p.distanciaKm - distancia) < Math.abs(perfil[mejor].distanciaKm - distancia)) mejor = i;
    });
    setIndiceActivo(mejor);
    const punto = perfil[mejor];
    if (onHoverPunto && punto.latitud !== undefined && punto.longitud !== undefined) {
      onHoverPunto([punto.latitud, punto.longitud]);
    }
  };

  const alSalir = () => {
    setIndiceActivo(null);
    onHoverPunto?.(null);
  };

  const activo = indiceActivo !== null ? perfil[indiceActivo] : null;

  return (
    <div className="w-full bg-surface-container-low rounded-xl p-3 border border-outline-variant/30 space-y-2">
      <div className="flex items-center justify-between text-xs">
        <div className="flex items-center gap-1 text-primary font-bold">
          <span className="material-symbols-outlined text-[16px]">terrain</span>
          <span>Perfil de elevación</span>
        </div>
        <div className="flex items-center gap-3 text-[11px] text-on-surface-variant font-medium">
          <span className="text-primary font-semibold" aria-label="Desnivel positivo">+{ganada} m</span>
          <span className="text-secondary font-semibold" aria-label="Desnivel negativo">-{perdida} m</span>
        </div>
      </div>

      <div className="w-full h-18 relative">
        <svg
          viewBox={`0 0 ${ancho} ${alto}`}
          className="w-full h-full overflow-visible cursor-crosshair"
          preserveAspectRatio="none"
          onMouseMove={alMover}
          onMouseLeave={alSalir}
          role="img"
          aria-label={`Altitud entre ${Math.round(minElev)} y ${Math.round(maxElev)} metros a lo largo de ${maxDist} km`}
        >
          <defs>
            <linearGradient id="elevationGrad" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#006948" stopOpacity="0.4" />
              <stop offset="100%" stopColor="#006948" stopOpacity="0.02" />
            </linearGradient>
          </defs>
          <path d={area} fill="url(#elevationGrad)" />
          <path d={linea} fill="none" stroke="#006948" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
          {activo && (
            <>
              <line x1={x(activo)} x2={x(activo)} y1={0} y2={alto} stroke="#006948" strokeWidth="1" strokeDasharray="3 2" />
              <circle cx={x(activo)} cy={y(activo)} r="3.5" fill="#006948" />
            </>
          )}
        </svg>
        <div className="absolute top-0 right-1 text-[9px] text-outline font-bold">{Math.round(maxElev)} m</div>
        <div className="absolute bottom-0 left-1 text-[9px] text-outline font-bold">{Math.round(minElev)} m</div>
        {activo && (
          <div className="absolute -top-5 left-1/2 -translate-x-1/2 text-[10px] bg-slate-900 text-white px-2 py-0.5 rounded-full">
            km {activo.distanciaKm.toFixed(2)} · {Math.round(activo.elevacionMetros)} m
          </div>
        )}
      </div>
    </div>
  );
};

export default PerfilElevacion;
