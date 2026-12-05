package pe.edu.untels.bicisafe.incidentes.dto;

import java.util.UUID;

public record CategoriaResponse(UUID id, String codigo, String nombre, String icono, int vigenciaMinutos,
                                boolean activa) {
}
