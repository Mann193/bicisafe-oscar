package pe.edu.untels.bicisafe.rutas.controller;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.untels.bicisafe.rutas.dto.LugarResponse;
import pe.edu.untels.bicisafe.rutas.dto.RutaResponse;
import pe.edu.untels.bicisafe.rutas.service.RutaService;

/** /api/v1/rutas: calcular ruta con elevación e incidentes y geocodificar direcciones (E2). */
@RestController
@RequestMapping("/api/v1/rutas")
@Validated
public class RutaController {

    private final RutaService rutaService;

    public RutaController(RutaService rutaService) {
        this.rutaService = rutaService;
    }

    @GetMapping
    public RutaResponse calcular(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double latOrigen,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lngOrigen,
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double latDestino,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lngDestino) {
        return rutaService.calcular(latOrigen, lngOrigen, latDestino, lngDestino);
    }

    @GetMapping("/lugares")
    public List<LugarResponse> buscarLugares(@RequestParam("texto") String texto) {
        return rutaService.buscarLugares(texto);
    }

    @GetMapping("/lugares/inverso")
    public LugarResponse lugarEn(@RequestParam double lat, @RequestParam double lng) {
        return rutaService.lugarEn(lat, lng);
    }
}
