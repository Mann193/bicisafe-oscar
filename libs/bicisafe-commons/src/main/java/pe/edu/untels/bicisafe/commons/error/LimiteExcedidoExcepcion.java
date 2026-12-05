package pe.edu.untels.bicisafe.commons.error;

/** Se superó un límite de uso (HTTP 429). */
public class LimiteExcedidoExcepcion extends ExcepcionAplicacion {

    public LimiteExcedidoExcepcion(String mensaje) {
        super(429, null, mensaje);
    }

    public LimiteExcedidoExcepcion(String campo, String mensaje) {
        super(429, campo, mensaje);
    }
}
