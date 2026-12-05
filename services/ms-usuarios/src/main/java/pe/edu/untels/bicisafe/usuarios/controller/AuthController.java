package pe.edu.untels.bicisafe.usuarios.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaAutenticacion;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaMensaje;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaTokenServicio;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudLogin;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRecuperarPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRegistro;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRestablecerPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudTokenServicio;
import pe.edu.untels.bicisafe.usuarios.dto.TokenRevocadoResponse;
import pe.edu.untels.bicisafe.usuarios.service.RevocacionService;
import pe.edu.untels.bicisafe.usuarios.service.ServicioAutenticacion;
import pe.edu.untels.bicisafe.usuarios.service.ServicioRegistro;

/** /api/v1/auth: registro, verificación, sesión, recuperación, clave pública y tokens de servicio. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final ServicioRegistro servicioRegistro;
    private final ServicioAutenticacion servicioAutenticacion;
    private final RevocacionService revocacionService;

    public AuthController(ServicioRegistro servicioRegistro, ServicioAutenticacion servicioAutenticacion,
                          RevocacionService revocacionService) {
        this.servicioRegistro = servicioRegistro;
        this.servicioAutenticacion = servicioAutenticacion;
        this.revocacionService = revocacionService;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaMensaje registrar(@Valid @RequestBody SolicitudRegistro solicitud) {
        return servicioRegistro.registrar(solicitud);
    }

    @GetMapping("/verificar")
    public RespuestaMensaje verificar(@RequestParam String token) {
        return servicioRegistro.verificarCorreo(token);
    }

    @PostMapping("/login")
    public RespuestaAutenticacion iniciarSesion(@Valid @RequestBody SolicitudLogin solicitud) {
        return servicioAutenticacion.iniciarSesion(solicitud);
    }

    /** Cierra la sesión también en el servidor: el token deja de valer (HU-02). */
    @PostMapping("/logout")
    public RespuestaMensaje cerrarSesion(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        if (autorizacion != null && autorizacion.startsWith("Bearer ")) {
            revocacionService.cerrarSesion(autorizacion.substring(7));
        }
        return new RespuestaMensaje("Sesión finalizada exitosamente.");
    }

    /** Identificadores de los tokens cerrados que aún no vencen (los descargan el gateway y los servicios). */
    @GetMapping("/revocados")
    public List<TokenRevocadoResponse> revocados() {
        return revocacionService.vigentes();
    }

    @PostMapping("/recuperar-password")
    public RespuestaMensaje recuperar(@Valid @RequestBody SolicitudRecuperarPassword solicitud) {
        servicioAutenticacion.solicitarRecuperacion(solicitud);
        return new RespuestaMensaje(
                "Si el correo está registrado, recibirás un enlace de recuperación válido por 15 minutos.");
    }

    @PostMapping("/restablecer-password")
    public RespuestaMensaje restablecer(@Valid @RequestBody SolicitudRestablecerPassword solicitud) {
        servicioAutenticacion.restablecerPassword(solicitud);
        return new RespuestaMensaje("Tu contraseña ha sido actualizada exitosamente.");
    }

    /** Clave pública en formato JWKS para validar la firma RS256 de los JWT. */
    @GetMapping("/jwks")
    public Map<String, Object> jwks() {
        return servicioAutenticacion.clavePublica();
    }

    /** Emite un token con rol SERVICIO para las llamadas entre microservicios. */
    @PostMapping("/token-servicio")
    public RespuestaTokenServicio tokenServicio(@Valid @RequestBody SolicitudTokenServicio solicitud) {
        return servicioAutenticacion.emitirTokenServicio(solicitud);
    }
}
