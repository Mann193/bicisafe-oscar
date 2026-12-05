package pe.edu.untels.bicisafe.commons.error;

/** El usuario no puede realizar la acción (HTTP 403). */
public class ProhibidoExcepcion extends ExcepcionAplicacion {

    public ProhibidoExcepcion(String mensaje) {
        super(403, null, mensaje);
    }

    public ProhibidoExcepcion(String campo, String mensaje) {
        super(403, campo, mensaje);
    }
}
