package pe.edu.untels.bicisafe.usuarios.evento;

/** Eventos que emite y recibe ms-usuarios (Tabla 14 del DAS). */
public final class TiposEvento {

    // Emitidos (destino: ms-alertas)
    public static final String USUARIO_REGISTRADO = "UsuarioRegistrado";
    public static final String RECUPERACION_SOLICITADA = "RecuperacionSolicitada";
    public static final String CUENTA_ELIMINADA = "CuentaEliminada";

    // Recibidos (emisor: ms-incidentes)
    public static final String REPORTE_OCULTADO = "ReporteOcultado";
    public static final String INCIDENTE_CONFIRMADO_POR_COMUNIDAD = "IncidenteConfirmadoPorComunidad";

    public static final String DESTINO_ALERTAS = "ms-alertas";

    private TiposEvento() {
    }
}
