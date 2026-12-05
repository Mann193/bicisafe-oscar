package pe.edu.untels.bicisafe.commons.error;

/** El recurso solicitado no existe (HTTP 404). */
public class NoEncontradoExcepcion extends ExcepcionAplicacion {

    public NoEncontradoExcepcion(String mensaje) {
        super(404, null, mensaje);
    }

    public NoEncontradoExcepcion(String campo, String mensaje) {
        super(404, campo, mensaje);
    }
}
