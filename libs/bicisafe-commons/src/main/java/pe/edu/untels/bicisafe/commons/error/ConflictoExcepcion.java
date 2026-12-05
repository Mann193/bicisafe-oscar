package pe.edu.untels.bicisafe.commons.error;

/** La acción entra en conflicto con el estado actual (valor duplicado, voto repetido) (HTTP 409). */
public class ConflictoExcepcion extends ExcepcionAplicacion {

    public ConflictoExcepcion(String mensaje) {
        super(409, null, mensaje);
    }

    public ConflictoExcepcion(String campo, String mensaje) {
        super(409, campo, mensaje);
    }
}
