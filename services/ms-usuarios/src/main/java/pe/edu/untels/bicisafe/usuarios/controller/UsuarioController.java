package pe.edu.untels.bicisafe.usuarios.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.untels.bicisafe.commons.seguridad.UsuarioActual;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaMensaje;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaUsuario;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudActualizarPerfil;
import pe.edu.untels.bicisafe.usuarios.service.ServicioPerfil;

/** /api/v1/usuarios: perfil y reputación del usuario autenticado (HU-04, RNF-10). */
@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final ServicioPerfil servicioPerfil;

    public UsuarioController(ServicioPerfil servicioPerfil) {
        this.servicioPerfil = servicioPerfil;
    }

    @GetMapping("/me")
    public RespuestaUsuario perfil(@AuthenticationPrincipal Jwt jwt) {
        return servicioPerfil.obtener(UsuarioActual.desde(jwt).id());
    }

    @PutMapping("/me")
    public RespuestaUsuario actualizar(@AuthenticationPrincipal Jwt jwt,
                                       @Valid @RequestBody SolicitudActualizarPerfil solicitud) {
        return servicioPerfil.actualizarNombre(UsuarioActual.desde(jwt).id(), solicitud.nombre());
    }

    @DeleteMapping("/me")
    public RespuestaMensaje eliminar(@AuthenticationPrincipal Jwt jwt) {
        servicioPerfil.eliminarCuenta(UsuarioActual.desde(jwt).id());
        return new RespuestaMensaje("Cuenta eliminada exitosamente.");
    }
}
