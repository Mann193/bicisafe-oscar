import React, { useState, useEffect, useCallback, useMemo } from 'react';
import Navbar from './components/layout/Navbar';
import BottomNav from './components/layout/BottomNav';
import MapaInteractivo from './components/mapa/MapaInteractivo';
import PlanificadorRuta from './components/rutas/PlanificadorRuta';
import ReportarIncidenciaModal from './components/incidentes/ReportarIncidenciaModal';
import ValidarIncidentes from './components/incidentes/ValidarIncidentes';
import Login from './pages/Login';
import Registro from './pages/Registro';
import VerificarCorreo from './pages/VerificarCorreo';
import RecuperarPassword from './pages/RecuperarPassword';
import RestablecerPassword from './pages/RestablecerPassword';
import Perfil from './pages/Perfil';
import PanelAdmin from './pages/PanelAdmin';
import {
  fetchIncidentesActivos,
  reportarIncidenteApi,
  votarIncidenteApi,
  NuevoReporte
} from './services/incidenteService';
import { CYCLEWAYS_LIMA } from './services/mockData';
import useGeolocalizacion from './hooks/useGeolocalizacion';
import { ProveedorSesion, useSesion } from './context/SesionContext';
import { Incident, TipoVoto } from './types';
import { RutaPlanificada } from './types/rutas';

type Vista = 'mapa' | 'validar' | 'reportar' | 'login' | 'registro' | 'verificar' | 'recuperar' | 'restablecer' | 'perfil' | 'admin';

interface ContenidoAppProps {
  tokenVerificacion: string | null;
  tokenRestablecer: string | null;
  /** HU-17: enlaces del correo de alerta (?incidente=<id> abre el incidente; ?vista=perfil abre el perfil). */
  incidenteInicial?: string | null;
  vistaInicial?: string | null;
}

/**
 * E1: session gating (registration/verification/login; only an authenticated
 * cyclist reports or validates). E2/E3: real route planning and incident
 * persistence through the services, both resilient to a disconnected backend.
 */
const ContenidoApp: React.FC<ContenidoAppProps> = ({ tokenVerificacion, tokenRestablecer, incidenteInicial, vistaInicial }) => {
  const { token, usuario, cerrarSesion } = useSesion();
  const [vista, setVista] = useState<Vista>(
    tokenRestablecer ? 'restablecer'
      : tokenVerificacion ? 'verificar'
      : vistaInicial === 'perfil' ? (usuario ? 'perfil' : 'login')
      : 'mapa'
  );
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [cycleways] = useState(CYCLEWAYS_LIMA);
  const [plannedRoute, setPlannedRoute] = useState<RutaPlanificada | null>(null);
  const [routeIncidents, setRouteIncidents] = useState<Incident[] | null>(null);
  const [routingError, setRoutingError] = useState<string | null>(null);
  const [isReportModalOpen, setIsReportModalOpen] = useState(false);
  const [isPickingLocation, setIsPickingLocation] = useState(false);
  const [pickedCoords, setPickedCoords] = useState<{ lat: number; lng: number } | null>(null);
  const [reputationScore, setReputationScore] = useState(usuario?.reputacion ?? 15);
  const [notification, setNotification] = useState<string | null>(null);
  const [puntoElevacion, setPuntoElevacion] = useState<[number, number] | null>(null);

  // El voto de cada usuario lo guarda ms-incidentes (restricción única); la SPA solo lo muestra.
  const votedIncidentIds = useMemo(() => {
    const votos: Record<string, 'CONFIRM' | 'RESOLVE'> = {};
    [...incidents, ...(routeIncidents ?? [])].forEach(i => {
      if (i.myVote) votos[i.id] = i.myVote === 'CONFIRMAR' ? 'CONFIRM' : 'RESOLVE';
    });
    return votos;
  }, [incidents, routeIncidents]);

  // Hook de Geolocalización con alta precisión (GPS / Triangulación satelital)
  const { coords: userCoords, accuracy, isHighAccuracy, obtenerUbicacion: handleGetLocation } = useGeolocalizacion();

  const showNotification = (msg: string) => {
    setNotification(msg);
    setTimeout(() => {
      setNotification(null);
    }, 4000);
  };

  // Sincronizar reputación con la sesión activa
  useEffect(() => {
    if (usuario?.reputacion !== undefined) {
      setReputationScore(usuario.reputacion);
    }
  }, [usuario]);

  // Incidentes vigentes del mapa (HU-10); con sesión incluyen el voto del usuario.
  const cargarIncidentes = useCallback(async () => {
    try {
      setIncidents(await fetchIncidentesActivos(token));
    } catch (err: any) {
      showNotification(err.message || 'No se pudieron cargar los incidentes.');
    }
  }, [token]);

  useEffect(() => {
    cargarIncidentes();
  }, [cargarIncidentes]);

  useEffect(() => {
    if (vista === 'validar' || vista === 'mapa') {
      cargarIncidentes();
    }
  }, [vista, cargarIncidentes]);

  /** Reemplaza el incidente con la versión del servidor; si dejó de estar vigente, lo quita. */
  const actualizarIncidente = (actualizado: Incident) => {
    const vigente = ['PENDING', 'DISPUTED', 'CONFIRMED'].includes(actualizado.status);
    const reemplazar = (lista: Incident[]) => vigente
      ? lista.map(i => (i.id === actualizado.id ? actualizado : i))
      : lista.filter(i => i.id !== actualizado.id);
    setIncidents(reemplazar);
    setRouteIncidents(prev => (prev ? reemplazar(prev) : prev));
  };

  // HU-12 y HU-13: un voto por usuario e incidente (lo valida ms-incidentes).
  const votar = async (id: string, tipo: TipoVoto) => {
    if (!token) {
      setVista('login');
      showNotification('Inicia sesión para validar incidentes.');
      return;
    }
    try {
      const actualizado = await votarIncidenteApi(id, tipo, token);
      actualizarIncidente(actualizado);
      if (actualizado.status === 'CONFIRMED' && tipo === 'CONFIRMAR') {
        showNotification('Incidente confirmado por la comunidad');
      } else if (actualizado.status === 'RESOLVED') {
        showNotification('La comunidad marcó el incidente como resuelto');
      } else {
        showNotification(tipo === 'CONFIRMAR' ? 'Confirmación registrada' : 'Marca «ya no existe» registrada');
      }
    } catch (err: any) {
      showNotification(err.message || 'No se pudo registrar tu voto');
    }
  };

  const handleConfirmIncident = (id: string) => votar(id, 'CONFIRMAR');
  const handleRejectIncident = (id: string) => votar(id, 'YA_NO_EXISTE');

  // HU-11: reportar un incidente (ubicación del mapa o GPS, foto opcional)
  const handleNewReport = async (reporte: NuevoReporte, foto: Blob | null): Promise<boolean> => {
    if (!token) return false;
    try {
      const guardado = await reportarIncidenteApi(reporte, foto, token);
      setIncidents(prev => [guardado, ...prev]);
      setPickedCoords(null);
      showNotification('Incidente reportado: aparece como Pendiente');
      return true;
    } catch (err: any) {
      showNotification(err.message || 'Error al reportar');
      return false;
    }
  };

  const handleSelectMapLocation = (lat: number, lng: number) => {
    setPickedCoords({ lat, lng });
    setIsPickingLocation(false);
    setIsReportModalOpen(true);
    showNotification(`📍 Coordenadas fijadas en mapa (${lat.toFixed(4)}, ${lng.toFixed(4)})`);
  };

  /** E1: solo el ciclista autenticado abre el asistente de reporte. */
  const abrirReporteOCuenta = () => {
    if (!usuario) {
      setVista('login');
      showNotification('Inicia sesión para reportar y validar incidentes.');
      return;
    }
    setIsReportModalOpen(true);
  };

  /** E1: la validación comunitaria requiere sesión de ciclista. */
  const abrirValidarOCuenta = () => {
    if (!usuario) {
      setVista('login');
      showNotification('Inicia sesión para reportar y validar incidentes.');
      return;
    }
    setVista('validar');
  };

  const manejarLogout = () => {
    cerrarSesion();
    setVista('mapa');
    showNotification('Sesión cerrada correctamente.');
  };

  return (
    <div className="w-full min-h-screen bg-background text-on-surface antialiased flex flex-col justify-between">

      {/* Top Navbar */}
      <Navbar
        currentTab={vista}
        onSelectTab={(tab: string) => {
          if (tab === 'reportar') {
            abrirReporteOCuenta();
          } else if (tab === 'validar') {
            abrirValidarOCuenta();
          } else if (tab === 'login' && usuario) {
            showNotification('Ya tienes sesión activa. Usa el botón de salir en la barra superior.');
          } else {
            setVista(tab as Vista);
          }
        }}
        usuario={{ correo: usuario?.correo ?? null, nombre: usuario?.nombre ?? null, rol: usuario?.rol ?? null }}
        onLogout={manejarLogout}
      />

      {/* Floating Notification Toast */}
      {notification && (
        <div className="fixed top-20 right-4 z-50 bg-slate-900 text-white px-4 py-2.5 rounded-full shadow-2xl text-xs sm:text-sm font-semibold flex items-center gap-2 border border-white/10 animate-fadeIn">
          <span>{notification}</span>
        </div>
      )}

      {/* Main Content Area */}
      <main className="flex-1 w-full pt-16 pb-16 md:pb-0 relative">

        {/* TAB: MAPA (HU1, HU2, HU3, HU4, HU6) */}
        {vista === 'mapa' && (
          <div className="relative w-full h-[calc(100vh-4rem)]">

            {/* Mapa Interactivo Leaflet */}
            <MapaInteractivo
              incidents={incidents}
              cycleways={cycleways}
              plannedRoute={plannedRoute}
              routeIncidents={routeIncidents}
              routingError={routingError}
              userCoords={userCoords}
              accuracy={accuracy}
              isHighAccuracy={isHighAccuracy}
              onConfirmIncident={handleConfirmIncident}
              onRejectIncident={handleRejectIncident}
              onSelectMapLocation={handleSelectMapLocation}
              onRecenterGPS={handleGetLocation}
              isPickingLocation={isPickingLocation}
              votedIncidentIds={votedIncidentIds}
              highlightPoint={puntoElevacion}
              incidenteInicialId={incidenteInicial}
            />

            {/* Planificador de Ruta (Desktop) */}
            <div className="absolute top-16 left-4 z-30 max-w-sm hidden md:block">
              <PlanificadorRuta
                onRouteCalculated={setPlannedRoute}
                onRoutingError={setRoutingError}
                userCoords={userCoords}
                onUseCurrentLocation={handleGetLocation}
                onFilterIncidentsOnRoute={setRouteIncidents}
                onHoverElevation={setPuntoElevacion}
              />
            </div>

            {/* Planificador de Ruta (Mobile) */}
            <div className="md:hidden absolute bottom-20 left-4 right-4 z-30">
              <PlanificadorRuta
                onRouteCalculated={setPlannedRoute}
                onRoutingError={setRoutingError}
                userCoords={userCoords}
                onUseCurrentLocation={handleGetLocation}
                onFilterIncidentsOnRoute={setRouteIncidents}
              />
            </div>

          </div>
        )}

        {/* TAB: VALIDACIÓN COMUNITARIA / INCIDENCIAS (requiere sesión de ciclista) */}
        {vista === 'validar' && usuario && (
          <ValidarIncidentes
            incidents={incidents}
            onConfirmIncident={handleConfirmIncident}
            onRejectIncident={handleRejectIncident}
            reputationScore={reputationScore}
            votedIncidentIds={votedIncidentIds}
            onIncidentUpdated={actualizarIncidente}
          />
        )}

        {/* TAB: LOGIN (HU5) */}
        {vista === 'login' && (
          <Login
            onLoginSuccess={(correo) => {
              setVista('mapa');
              showNotification(`¡Bienvenido de vuelta, ${correo}!`);
            }}
            onNavigateToRegister={() => setVista('registro')}
            onNavigateToRecover={() => setVista('recuperar')}
          />
        )}

        {/* TAB: RECUPERAR CONTRASEÑA (HU-03) */}
        {vista === 'recuperar' && (
          <RecuperarPassword
            onVolverALogin={() => setVista('login')}
          />
        )}

        {/* TAB: RESTABLECER CONTRASEÑA (HU-03) */}
        {vista === 'restablecer' && (
          <RestablecerPassword
            token={tokenRestablecer || ''}
            onSuccess={() => {
              setVista('login');
              showNotification('¡Contraseña actualizada! Ya puedes iniciar sesión.');
            }}
            onVolverALogin={() => setVista('login')}
          />
        )}

        {/* TAB: PERFIL Y REPUTACIÓN (HU-04, RNF-10) */}
        {vista === 'perfil' && usuario && (
          <Perfil
            onVolverAlMapa={() => setVista('mapa')}
            onLogout={manejarLogout}
            showNotification={showNotification}
            onAbrirRuta={(ruta) => {
              setPlannedRoute(ruta);
              setRouteIncidents(null);
              setVista('mapa');
            }}
          />
        )}

        {/* TAB: PANEL DE ADMINISTRACIÓN (E5, solo rol ADMIN) */}
        {vista === 'admin' && usuario?.rol === 'ADMIN' && (
          <PanelAdmin showNotification={showNotification} />
        )}

        {/* TAB: REGISTRO (HU5) */}
        {vista === 'registro' && (
          <Registro
            onSuccess={() => {
              setVista('login');
              showNotification('Revisa tu correo: te enviamos el enlace de verificación.');
            }}
            onNavigateToLogin={() => setVista('login')}
          />
        )}

        {/* TAB: VERIFICACIÓN (llega desde el enlace del correo ?token=...) */}
        {vista === 'verificar' && tokenVerificacion && (
          <VerificarCorreo
            token={tokenVerificacion}
            onNavigateToLogin={() => setVista('login')}
          />
        )}

      </main>

      {/* Modal de Reporte de Incidente (requiere sesión; se abre desde Navbar/BottomNav) */}
      <ReportarIncidenciaModal
        isOpen={isReportModalOpen}
        onClose={() => setIsReportModalOpen(false)}
        onSubmitReport={handleNewReport}
        onTriggerMapPicker={() => {
          setIsPickingLocation(true);
          setVista('mapa');
        }}
        pickedCoords={pickedCoords}
        userCoords={userCoords}
        onUseCurrentLocation={handleGetLocation}
      />

      {/* Mobile Bottom Navigation */}
      <BottomNav
        currentTab={vista}
        onSelectTab={(tab: string) => {
          if (tab === 'reportar') {
            abrirReporteOCuenta();
          } else if (tab === 'validar') {
            abrirValidarOCuenta();
          } else if (tab === 'login' && usuario) {
            setVista('perfil');
          } else {
            setVista(tab as Vista);
          }
        }}
        pendingCount={incidents.filter(i => i.status === 'PENDING').length}
        isLoggedIn={Boolean(usuario)}
      />

    </div>
  );
};

/** Reads ?token=... or ?resetToken=... from email links before mounting the app shell. */
export const App: React.FC = () => {
  const searchParams = new URLSearchParams(window.location.search);
  const tokenVerificacion = searchParams.get('token');
  const tokenRestablecer = searchParams.get('resetToken');
  const incidenteInicial = searchParams.get('incidente');
  const vistaInicial = searchParams.get('vista');

  return (
    <ProveedorSesion>
      <ContenidoApp
        tokenVerificacion={tokenVerificacion}
        tokenRestablecer={tokenRestablecer}
        incidenteInicial={incidenteInicial}
        vistaInicial={vistaInicial}
      />
    </ProveedorSesion>
  );
};

export default App;
