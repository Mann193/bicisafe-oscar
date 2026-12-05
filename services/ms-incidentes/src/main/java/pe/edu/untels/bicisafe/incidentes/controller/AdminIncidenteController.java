package pe.edu.untels.bicisafe.incidentes.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.untels.bicisafe.commons.seguridad.UsuarioActual;
import pe.edu.untels.bicisafe.incidentes.admin.CategoriaService;
import pe.edu.untels.bicisafe.incidentes.admin.EstadisticasIncidentesService;
import pe.edu.untels.bicisafe.incidentes.admin.ParametroService;
import pe.edu.untels.bicisafe.incidentes.dto.ActualizarParametroRequest;
import pe.edu.untels.bicisafe.incidentes.dto.CambioParametroResponse;
import pe.edu.untels.bicisafe.incidentes.dto.CategoriaRequest;
import pe.edu.untels.bicisafe.incidentes.dto.CategoriaResponse;
import pe.edu.untels.bicisafe.incidentes.dto.EstadisticasIncidentesResponse;
import pe.edu.untels.bicisafe.incidentes.dto.ParametroResponse;

/** Panel de administración: parámetros (HU-18), categorías (HU-19) y estadísticas (HU-20). Solo ADMIN. */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminIncidenteController {

    private final ParametroService parametros;
    private final CategoriaService categorias;
    private final EstadisticasIncidentesService estadisticas;

    public AdminIncidenteController(ParametroService parametros, CategoriaService categorias,
                                    EstadisticasIncidentesService estadisticas) {
        this.parametros = parametros;
        this.categorias = categorias;
        this.estadisticas = estadisticas;
    }

    @GetMapping("/parametros")
    public List<ParametroResponse> listarParametros() {
        return parametros.listar();
    }

    @PutMapping("/parametros/{clave}")
    public ParametroResponse actualizarParametro(@PathVariable String clave,
                                                 @Valid @RequestBody ActualizarParametroRequest solicitud,
                                                 @AuthenticationPrincipal Jwt jwt) {
        return parametros.actualizar(clave, solicitud.valor(), UsuarioActual.desde(jwt).id());
    }

    @GetMapping("/parametros/historial")
    public List<CambioParametroResponse> historial() {
        return parametros.historial();
    }

    @GetMapping("/categorias")
    public List<CategoriaResponse> listarCategorias() {
        return categorias.listarTodas();
    }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse crearCategoria(@Valid @RequestBody CategoriaRequest solicitud) {
        return categorias.crear(solicitud);
    }

    @PutMapping("/categorias/{id}")
    public CategoriaResponse actualizarCategoria(@PathVariable UUID id, @Valid @RequestBody CategoriaRequest solicitud) {
        return categorias.actualizar(id, solicitud);
    }

    @GetMapping("/estadisticas/incidentes")
    public EstadisticasIncidentesResponse estadisticas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return estadisticas.calcular(desde, hasta);
    }
}
