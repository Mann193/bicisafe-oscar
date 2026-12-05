package pe.edu.untels.bicisafe.commons.error;

/**
 * Excepción base de los servicios. Lleva el código HTTP con el que se responde y,
 * opcionalmente, el campo del formulario al que se refiere el mensaje.
 */
public abstract class ExcepcionAplicacion extends RuntimeException {

    private final int estadoHttp;
    private final String campo;

    protected ExcepcionAplicacion(int estadoHttp, String campo, String mensaje) {
        super(mensaje);
        this.estadoHttp = estadoHttp;
        this.campo = campo;
    }

    public int getEstadoHttp() {
        return estadoHttp;
    }

    public String getCampo() {
        return campo;
    }
}
