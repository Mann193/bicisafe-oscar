package pe.edu.untels.bicisafe.alertas.service;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.alertas.domain.Destinatario;
import pe.edu.untels.bicisafe.alertas.repository.DestinatarioRepository;
import pe.edu.untels.bicisafe.alertas.repository.RutaGuardadaRepository;

/** Correos de cuenta (HU-01, HU-03) y datos de contacto recibidos por eventos de ms-usuarios. */
@Service
public class DestinatarioService {

    private final DestinatarioRepository destinatarios;
    private final RutaGuardadaRepository rutas;
    private final ServicioCorreo correo;

    public DestinatarioService(DestinatarioRepository destinatarios, RutaGuardadaRepository rutas,
                               ServicioCorreo correo) {
        this.destinatarios = destinatarios;
        this.rutas = rutas;
        this.correo = correo;
    }

    @Transactional
    public void usuarioRegistrado(UUID usuarioId, String correoUsuario, String nombre, String enlace) {
        guardar(usuarioId, correoUsuario, nombre);
        correo.enviarVerificacion(correoUsuario, nombre, enlace);
    }

    @Transactional
    public void recuperacionSolicitada(UUID usuarioId, String correoUsuario, String nombre, String enlace) {
        guardar(usuarioId, correoUsuario, nombre);
        correo.enviarRecuperacion(correoUsuario, nombre, enlace);
    }

    /** RNF-10: al eliminar la cuenta se borran sus rutas y su correo de este esquema. */
    @Transactional
    public void cuentaEliminada(UUID usuarioId) {
        rutas.eliminarDeUsuario(usuarioId);
        destinatarios.deleteById(usuarioId);
    }

    private void guardar(UUID usuarioId, String correoUsuario, String nombre) {
        Instant ahora = Instant.now();
        destinatarios.findById(usuarioId).ifPresentOrElse(
                d -> d.actualizar(correoUsuario, nombre, ahora),
                () -> destinatarios.save(new Destinatario(usuarioId, correoUsuario, nombre, ahora)));
    }
}
