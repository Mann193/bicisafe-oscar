package pe.edu.untels.bicisafe.commons.error;

/** Datos de entrada que no cumplen una regla (HTTP 400). */
public class SolicitudInvalidaExcepcion extends ExcepcionAplicacion {

    public SolicitudInvalidaExcepcion(String mensaje) {
        super(400, null, mensaje);
    }

    public SolicitudInvalidaExcepcion(String campo, String mensaje) {
        super(400, campo, mensaje);
    }
}
