package pe.edu.untels.bicisafe.commons.error;

/** Credenciales ausentes o incorrectas (HTTP 401). */
public class NoAutenticadoExcepcion extends ExcepcionAplicacion {

    public NoAutenticadoExcepcion(String mensaje) {
        super(401, null, mensaje);
    }

    public NoAutenticadoExcepcion(String campo, String mensaje) {
        super(401, campo, mensaje);
    }
}
