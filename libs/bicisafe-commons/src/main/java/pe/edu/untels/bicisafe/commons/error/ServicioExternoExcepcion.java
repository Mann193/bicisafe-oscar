package pe.edu.untels.bicisafe.commons.error;

/** Un servicio externo o interno no respondió correctamente (HTTP 502). */
public class ServicioExternoExcepcion extends ExcepcionAplicacion {

    public ServicioExternoExcepcion(String mensaje) {
        super(502, null, mensaje);
    }

    public ServicioExternoExcepcion(String campo, String mensaje) {
        super(502, campo, mensaje);
    }
}
