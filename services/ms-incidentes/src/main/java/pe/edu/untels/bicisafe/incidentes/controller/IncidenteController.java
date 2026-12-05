package pe.edu.untels.bicisafe.incidentes.controller;

import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.seguridad.UsuarioActual;
import pe.edu.untels.bicisafe.incidentes.admin.CategoriaService;
import pe.edu.untels.bicisafe.incidentes.dto.CategoriaResponse;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteRequest;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteResponse;
import pe.edu.untels.bicisafe.incidentes.dto.ReporteAbusoRequest;
import pe.edu.untels.bicisafe.incidentes.dto.VotoRequest;
import pe.edu.untels.bicisafe.incidentes.service.IncidenteService;

/**
 * /api/v1/incidentes: mapa, reporte, votos, reporte de abuso y la consulta /cercanos que
 * usa ms-rutas con su token de servicio (Tabla 13).
 */
@RestController
@RequestMapping("/api/v1/incidentes")
public class IncidenteController {

    private final IncidenteService incidenteService;
    private final CategoriaService categoriaService;

    public IncidenteController(IncidenteService incidenteService, CategoriaService categoriaService) {
        this.incidenteService = incidenteService;
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public List<IncidenteResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return incidenteService.listarVigentes(usuarioId(jwt));
    }

    @GetMapping("/{id}")
    public IncidenteResponse obtener(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return incidenteService.obtener(id, usuarioId(jwt));
    }

    /** Categorías activas para el formulario de reporte (HU-11, HU-19). */
    @GetMapping("/categorias")
    public List<CategoriaResponse> categorias() {
        return categoriaService.listarActivas();
    }

    @GetMapping("/mios")
    public List<IncidenteResponse> mios(@AuthenticationPrincipal Jwt jwt) {
        return incidenteService.listarDelAutor(usuarioId(jwt));
    }

    /** Reporte con foto opcional (multipart: parte «datos» en JSON y parte «foto»). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public IncidenteResponse reportarConFoto(@Valid @RequestPart("datos") IncidenteRequest datos,
                                             @RequestPart(value = "foto", required = false) MultipartFile foto,
                                             @AuthenticationPrincipal Jwt jwt) {
        return incidenteService.reportar(datos, bytes(foto), usuarioId(jwt));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public IncidenteResponse reportar(@Valid @RequestBody IncidenteRequest datos, @AuthenticationPrincipal Jwt jwt) {
        return incidenteService.reportar(datos, null, usuarioId(jwt));
    }

    @PostMapping("/{id}/votos")
    public IncidenteResponse votar(@PathVariable UUID id, @Valid @RequestBody VotoRequest voto,
                                   @AuthenticationPrincipal Jwt jwt) {
        UsuarioActual usuario = UsuarioActual.desde(jwt);
        return incidenteService.votar(id, voto.tipo(), usuario.id(), usuario.reputacion());
    }

    @PostMapping("/{id}/reportes-abuso")
    public IncidenteResponse reportarAbuso(@PathVariable UUID id, @Valid @RequestBody ReporteAbusoRequest reporte,
                                           @AuthenticationPrincipal Jwt jwt) {
        return incidenteService.reportarAbuso(id, reporte.motivo(), reporte.comentario(), usuarioId(jwt));
    }

    /** Solo para otros servicios (rol SERVICIO): incidentes vigentes cerca del trazado (HU-09). */
    @GetMapping("/cercanos")
    public List<IncidenteResponse> cercanos(@RequestParam("ruta") String polilinea,
                                            @RequestParam(value = "radio", required = false) Double radio) {
        return incidenteService.cercanosATrazado(polilinea, radio);
    }

    /** Fotos del almacén local de desarrollo (en producción se usan URL firmadas de Supabase). */
    @GetMapping("/fotos/{nombre:[A-Za-z0-9-]+\\.jpg}")
    public ResponseEntity<byte[]> foto(@PathVariable String nombre) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofHours(1)))
                .body(incidenteService.leerFoto(nombre));
    }

    private static UUID usuarioId(Jwt jwt) {
        UsuarioActual usuario = UsuarioActual.desde(jwt);
        return usuario == null ? null : usuario.id();
    }

    private static byte[] bytes(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }
        try {
            return archivo.getBytes();
        } catch (IOException e) {
            throw new SolicitudInvalidaExcepcion("foto", "No se pudo leer la foto.");
        }
    }
}
