import React, { useEffect, useState } from 'react';
import type { CategoriaIncidente } from '../../types';
import { fetchCategorias, NuevoReporte } from '../../services/incidenteService';
import { lugarEnPunto } from '../../services/lugares';
import { comprimirFoto } from '../../services/compresionFoto';

interface ReportarIncidenciaModalProps {
  isOpen: boolean;
  onClose: () => void;
  /** Devuelve una promesa: el modal se cierra solo si el reporte se guardó. */
  onSubmitReport: (reporte: NuevoReporte, foto: Blob | null) => Promise<boolean>;
  onTriggerMapPicker: () => void;
  pickedCoords?: { lat: number; lng: number } | null;
  /** Ubicación actual del GPS, si el usuario la compartió (HU-11, criterio 1). */
  userCoords?: [number, number] | null;
  onUseCurrentLocation?: () => void;
}

const ICONOS: Record<string, string> = {
  bache: 'report_problem',
  obras: 'construction',
  bloqueo: 'block',
  iluminacion: 'lightbulb',
  otro: 'more_horiz',
};

/**
 * Reporte de incidente (HU-11): la ubicación se fija tocando el mapa o con la ubicación
 * actual; la foto es opcional y se comprime a 1 MB antes de subirla (AD-12).
 */
export const ReportarIncidenciaModal: React.FC<ReportarIncidenciaModalProps> = ({
  isOpen,
  onClose,
  onSubmitReport,
  onTriggerMapPicker,
  pickedCoords,
  userCoords,
  onUseCurrentLocation,
}) => {
  const [categorias, setCategorias] = useState<CategoriaIncidente[]>([]);
  const [categoria, setCategoria] = useState<string>('');
  const [ubicacion, setUbicacion] = useState<{ lat: number; lng: number } | null>(null);
  const [locationText, setLocationText] = useState('');
  const [distrito, setDistrito] = useState<string | null>(null);
  const [description, setDescription] = useState('');
  const [foto, setFoto] = useState<Blob | null>(null);
  const [photoPreview, setPhotoPreview] = useState<string | null>(null);
  const [esperandoGps, setEsperandoGps] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen || categorias.length > 0) return;
    fetchCategorias()
      .then((lista) => {
        setCategorias(lista);
        if (lista.length > 0) setCategoria(lista[0].codigo);
      })
      .catch(() => setError('No se pudieron cargar las categorías. Intenta de nuevo.'));
  }, [isOpen, categorias.length]);

  useEffect(() => {
    if (pickedCoords) fijarUbicacion(pickedCoords.lat, pickedCoords.lng);
  }, [pickedCoords]);

  useEffect(() => {
    if (esperandoGps && userCoords) {
      setEsperandoGps(false);
      fijarUbicacion(userCoords[0], userCoords[1]);
    }
  }, [esperandoGps, userCoords]);

  useEffect(() => () => {
    if (photoPreview) URL.revokeObjectURL(photoPreview);
  }, [photoPreview]);

  const fijarUbicacion = (lat: number, lng: number) => {
    setUbicacion({ lat, lng });
    setLocationText(`Punto (${lat.toFixed(5)}, ${lng.toFixed(5)})`);
    setDistrito(null);
    lugarEnPunto(lat, lng)
      .then((lugar) => {
        setLocationText(lugar.nombre);
        setDistrito(lugar.distrito ?? null);
      })
      .catch(() => { /* se conserva el texto con las coordenadas */ });
  };

  const usarGps = () => {
    setError(null);
    if (userCoords) {
      fijarUbicacion(userCoords[0], userCoords[1]);
      return;
    }
    setEsperandoGps(true);
    onUseCurrentLocation?.();
  };

  if (!isOpen) return null;

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const archivo = e.target.files?.[0];
    if (!archivo) return;
    // HU-11: fotos JPG o PNG de hasta 2 MB (luego se comprimen a 1 MB, AD-12).
    if (!['image/jpeg', 'image/png'].includes(archivo.type) || archivo.size > 2 * 1024 * 1024) {
      setError('La foto debe ser JPG o PNG de hasta 2 MB.');
      e.target.value = '';
      return;
    }
    setError(null);
    try {
      const comprimida = await comprimirFoto(archivo);
      setFoto(comprimida);
      setPhotoPreview(URL.createObjectURL(comprimida));
    } catch {
      setError('No se pudo procesar la foto. Prueba con otra imagen.');
    }
  };

  const quitarFoto = () => {
    setFoto(null);
    setPhotoPreview(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!ubicacion) {
      setError('Fija la ubicación tocando el mapa o usando tu ubicación actual.');
      return;
    }
    const seleccionada = categorias.find(c => c.codigo === categoria);
    const nombre = seleccionada?.nombre ?? 'Incidente';
    setEnviando(true);
    setError(null);
    const ok = await onSubmitReport({
      categoria,
      titulo: `${nombre} en la vía`,
      descripcion: description.trim() || `${nombre} reportado por la comunidad`,
      ubicacionTexto: locationText.trim().slice(0, 200) || 'Lima',
      distrito,
      latitud: ubicacion.lat,
      longitud: ubicacion.lng,
    }, foto);
    setEnviando(false);
    if (ok) {
      setDescription('');
      quitarFoto();
      setUbicacion(null);
      setLocationText('');
      onClose();
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-fadeIn">
      <div role="dialog" aria-modal="true" aria-labelledby="titulo-reporte"
        className="bg-surface-container-lowest rounded-2xl max-w-sm w-full p-5 shadow-xl border border-outline-variant/30 space-y-4">

        <div className="flex items-center justify-between pb-2 border-b border-surface-container">
          <div className="flex items-center gap-2">
            <span className="material-symbols-outlined text-primary text-[20px]">report</span>
            <h2 id="titulo-reporte" className="font-headline-sm text-sm font-bold text-on-surface">Reportar incidente</h2>
          </div>
          <button onClick={onClose} aria-label="Cerrar" className="text-outline hover:text-on-surface p-1 rounded-full cursor-pointer">
            <span className="material-symbols-outlined text-[18px]">close</span>
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <fieldset>
            <legend className="block text-xs font-semibold text-on-surface-variant mb-1.5">Tipo</legend>
            <div className="grid grid-cols-3 gap-1.5">
              {categorias.map((cat) => {
                const elegida = categoria === cat.codigo;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    aria-pressed={elegida}
                    onClick={() => setCategoria(cat.codigo)}
                    className={`flex items-center justify-center gap-1 p-2 rounded-xl border text-xs cursor-pointer transition-all ${
                      elegida
                        ? 'border-primary bg-primary/10 text-primary font-bold'
                        : 'border-surface-container bg-surface-container-low text-on-surface-variant hover:bg-surface-container'
                    }`}
                  >
                    <span className="material-symbols-outlined text-[16px]">{ICONOS[cat.codigo.toLowerCase()] ?? 'warning'}</span>
                    <span>{cat.nombre}</span>
                  </button>
                );
              })}
            </div>
          </fieldset>

          <div>
            <div className="flex items-center justify-between mb-1">
              <label htmlFor="ubicacion-reporte" className="text-xs font-semibold text-on-surface-variant">Ubicación</label>
              <div className="flex gap-3">
                <button type="button" onClick={usarGps}
                  className="text-[11px] text-primary hover:underline cursor-pointer flex items-center gap-0.5 font-medium">
                  <span className="material-symbols-outlined text-[13px]">my_location</span>
                  <span>{esperandoGps ? 'Ubicando…' : 'Mi ubicación'}</span>
                </button>
                <button type="button" onClick={() => { onTriggerMapPicker(); onClose(); }}
                  className="text-[11px] text-primary hover:underline cursor-pointer flex items-center gap-0.5 font-medium">
                  <span className="material-symbols-outlined text-[13px]">pin_drop</span>
                  <span>Tocar el mapa</span>
                </button>
              </div>
            </div>
            <input
              id="ubicacion-reporte"
              type="text"
              required
              value={locationText}
              onChange={(e) => setLocationText(e.target.value)}
              placeholder="Fija el punto en el mapa o con tu ubicación"
              className="w-full h-10 px-3 bg-surface-container-low text-on-surface text-xs rounded-xl outline-none focus:ring-2 focus:ring-primary border border-transparent"
            />
            {ubicacion && distrito && <p className="text-[10px] text-outline mt-1">Distrito: {distrito}</p>}
          </div>

          <div>
            <div className="flex items-center justify-between mb-1">
              <label htmlFor="detalle-reporte" className="text-xs font-semibold text-on-surface-variant">Detalle (opcional)</label>
              <span className="text-[10px] text-outline">{description.length}/120</span>
            </div>
            <textarea
              id="detalle-reporte"
              maxLength={120}
              rows={2}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Descripción breve"
              className="w-full p-2.5 bg-surface-container-low text-on-surface text-xs rounded-xl outline-none focus:ring-2 focus:ring-primary border border-transparent resize-none"
            />
          </div>

          <div>
            <span className="block text-xs font-semibold text-on-surface-variant mb-1">Foto (opcional)</span>
            <div className="flex items-center gap-2">
              <label className="cursor-pointer px-3 py-1.5 bg-surface-container-low hover:bg-surface-container rounded-xl text-xs font-medium text-on-surface-variant flex items-center gap-1.5 border border-outline-variant/40">
                <input type="file" accept="image/jpeg,image/png" onChange={handleFileChange} className="sr-only" />
                <span className="material-symbols-outlined text-[16px] text-primary">add_photo_alternate</span>
                <span>Subir foto</span>
                <span className="text-[10px] text-outline">(JPG o PNG, máx. 2 MB)</span>
              </label>
              {photoPreview && (
                <div className="relative inline-block">
                  <img src={photoPreview} alt="Foto del incidente" className="h-8 w-12 object-cover rounded-lg border border-outline-variant" />
                  <button type="button" onClick={quitarFoto} aria-label="Quitar foto"
                    className="absolute -top-1 -right-1 bg-error text-white rounded-full p-0.5 text-[10px]">
                    <span className="material-symbols-outlined text-[10px] block">close</span>
                  </button>
                </div>
              )}
            </div>
          </div>

          {error && <p role="alert" className="text-[11px] text-error font-medium">{error}</p>}

          <div className="pt-1">
            <button
              type="submit"
              disabled={enviando || !categoria}
              className="w-full h-10 bg-primary hover:bg-primary-container text-on-primary text-xs font-semibold rounded-full shadow-sm flex items-center justify-center gap-1.5 transition-all cursor-pointer disabled:opacity-60"
            >
              <span className="material-symbols-outlined text-[16px]">send</span>
              <span>{enviando ? 'Enviando…' : 'Enviar reporte'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default ReportarIncidenciaModal;
