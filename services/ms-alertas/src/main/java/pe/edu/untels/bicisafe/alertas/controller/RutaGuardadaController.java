package pe.edu.untels.bicisafe.alertas.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.untels.bicisafe.alertas.dto.CambiarAlertasRequest;
import pe.edu.untels.bicisafe.alertas.dto.GuardarRutaRequest;
import pe.edu.untels.bicisafe.alertas.dto.RespuestaMensaje;
import pe.edu.untels.bicisafe.alertas.dto.RutaGuardadaResponse;
import pe.edu.untels.bicisafe.alertas.service.RutaGuardadaService;
import pe.edu.untels.bicisafe.commons.seguridad.UsuarioActual;

/** /api/v1/rutas-guardadas: registrar, listar, abrir y eliminar rutas; activar o desactivar alertas. */
@RestController
@RequestMapping("/api/v1/rutas-guardadas")
public class RutaGuardadaController {

    private final RutaGuardadaService servicio;

    public RutaGuardadaController(RutaGuardadaService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RutaGuardadaResponse guardar(@Valid @RequestBody GuardarRutaRequest solicitud,
                                        @AuthenticationPrincipal Jwt jwt) {
        return servicio.guardar(usuario(jwt), solicitud);
    }

    @GetMapping
    public List<RutaGuardadaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return servicio.listar(usuario(jwt));
    }

    @GetMapping("/{id}")
    public RutaGuardadaResponse obtener(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return servicio.obtener(id, usuario(jwt));
    }

    @DeleteMapping("/{id}")
    public RespuestaMensaje eliminar(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        servicio.eliminar(id, usuario(jwt));
        return new RespuestaMensaje("Ruta frecuente eliminada.");
    }

    @PatchMapping("/{id}/alertas")
    public RutaGuardadaResponse cambiarAlertas(@PathVariable UUID id, @Valid @RequestBody CambiarAlertasRequest solicitud,
                                               @AuthenticationPrincipal Jwt jwt) {
        return servicio.cambiarAlertas(id, usuario(jwt), solicitud.activas());
    }

    private static UUID usuario(Jwt jwt) {
        return UsuarioActual.desde(jwt).id();
    }
}
