package pe.edu.untels.bicisafe.usuarios.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.untels.bicisafe.usuarios.dto.EstadisticasUsuarios;
import pe.edu.untels.bicisafe.usuarios.service.EstadisticasUsuariosService;

/** /api/v1/admin/estadisticas/usuarios (solo rol ADMIN). */
@RestController
@RequestMapping("/api/v1/admin/estadisticas/usuarios")
public class AdminUsuarioController {

    private final EstadisticasUsuariosService estadisticas;

    public AdminUsuarioController(EstadisticasUsuariosService estadisticas) {
        this.estadisticas = estadisticas;
    }

    @GetMapping
    public EstadisticasUsuarios estadisticas() {
        return estadisticas.calcular();
    }
}
