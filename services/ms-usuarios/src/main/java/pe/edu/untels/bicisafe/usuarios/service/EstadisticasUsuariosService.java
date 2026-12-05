package pe.edu.untels.bicisafe.usuarios.service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.usuarios.domain.EstadoUsuario;
import pe.edu.untels.bicisafe.usuarios.dto.EstadisticasUsuarios;
import pe.edu.untels.bicisafe.usuarios.dto.EstadisticasUsuarios.Conteo;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;

/** Estadísticas de usuarios y reputación (E5, solo rol ADMIN). */
@Service
public class EstadisticasUsuariosService {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final UsuarioRepository usuarios;

    public EstadisticasUsuariosService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public EstadisticasUsuarios calcular() {
        long activos = usuarios.countByEstado(EstadoUsuario.ACTIVO);
        long pendientes = usuarios.countByEstado(EstadoUsuario.PENDIENTE_VERIFICACION);
        long bloqueados = usuarios.countByEstado(EstadoUsuario.BLOQUEADO);
        double promedio = Math.round(usuarios.promedioReputacion(EstadoUsuario.ACTIVO) * 10) / 10.0;
        return new EstadisticasUsuarios(usuarios.count(), activos, pendientes, bloqueados, promedio,
                distribucion(usuarios.reputaciones(EstadoUsuario.ACTIVO)), porMes(usuarios.fechasRegistro()));
    }

    static List<Conteo> distribucion(List<Integer> reputaciones) {
        long[] rangos = new long[4];
        for (Integer r : reputaciones) {
            int valor = r == null ? 0 : r;
            rangos[Math.min(3, valor / 5)]++;
        }
        return List.of(new Conteo("0-4", rangos[0]), new Conteo("5-9", rangos[1]),
                new Conteo("10-14", rangos[2]), new Conteo("15-20", rangos[3]));
    }

    static List<Conteo> porMes(List<Instant> fechas) {
        Map<YearMonth, Long> conteo = new TreeMap<>();
        for (Instant fecha : fechas) {
            if (fecha != null) {
                conteo.merge(YearMonth.from(fecha.atZone(LIMA)), 1L, Long::sum);
            }
        }
        List<Conteo> resultado = new ArrayList<>();
        conteo.forEach((mes, total) -> resultado.add(new Conteo(mes.toString(), total)));
        return resultado;
    }
}
