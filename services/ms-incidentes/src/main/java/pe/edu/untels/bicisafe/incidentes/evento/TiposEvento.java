package pe.edu.untels.bicisafe.incidentes.evento;

/** Eventos que publica ms-incidentes (Tabla 14 del DAS). */
public final class TiposEvento {

    /** Destino ms-alertas: busca rutas guardadas a 500 m o menos y envía las alertas (HU-17). */
    public static final String INCIDENTE_CONFIRMADO = "IncidenteConfirmado";
    /** Destino ms-usuarios: suma puntos de reputación al autor (HU-04, HU-12). */
    public static final String INCIDENTE_CONFIRMADO_POR_COMUNIDAD = "IncidenteConfirmadoPorComunidad";
    /** Destino ms-usuarios: resta 5 puntos de reputación al autor (HU-14). */
    public static final String REPORTE_OCULTADO = "ReporteOcultado";

    public static final String DESTINO_ALERTAS = "ms-alertas";
    public static final String DESTINO_USUARIOS = "ms-usuarios";

    private TiposEvento() {
    }
}
