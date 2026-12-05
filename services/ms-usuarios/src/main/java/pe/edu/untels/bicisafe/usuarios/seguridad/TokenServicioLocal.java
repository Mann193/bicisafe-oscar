package pe.edu.untels.bicisafe.usuarios.seguridad;

import pe.edu.untels.bicisafe.commons.seguridad.ClienteTokenServicio;

/** ms-usuarios firma sus propios tokens de servicio sin llamarse a sí mismo por HTTP. */
public class TokenServicioLocal extends ClienteTokenServicio {

    private final EmisorJwt emisor;
    private final String nombreServicio;

    public TokenServicioLocal(EmisorJwt emisor, String nombreServicio) {
        this.emisor = emisor;
        this.nombreServicio = nombreServicio;
    }

    @Override
    public String obtener() {
        return emisor.tokenDeServicio(nombreServicio);
    }

    @Override
    public void invalidar() {
        // Cada llamada firma un token nuevo: no hay caché que invalidar.
    }
}
