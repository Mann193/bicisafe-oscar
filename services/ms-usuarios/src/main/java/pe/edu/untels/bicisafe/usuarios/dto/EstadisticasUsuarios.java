package pe.edu.untels.bicisafe.usuarios.dto;

import java.util.List;

/** Estadísticas de usuarios y reputación para el panel de administración (E5). */
public record EstadisticasUsuarios(
        long totalUsuarios,
        long activos,
        long pendientesVerificacion,
        long bloqueados,
        double reputacionPromedio,
        List<Conteo> distribucionReputacion,
        List<Conteo> registrosPorMes) {

    public record Conteo(String clave, long total) {
    }
}
