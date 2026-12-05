package pe.edu.untels.bicisafe.commons.evento;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Sobre técnico con el que viaja un evento de dominio entre servicios (Tabla 14 del DAS).
 * El receptor guarda {@code id} para ignorar duplicados (AD-04). Los datos son un mapa
 * simple para no compartir clases del dominio entre servicios.
 */
public record EventoDominio(UUID id, String tipo, String emisor, Instant fecha, Map<String, Object> datos) {

    public static final String RUTA_RECEPCION = "/eventos";

    public String texto(String clave) {
        Object valor = datos == null ? null : datos.get(clave);
        return valor == null ? null : valor.toString();
    }

    public Double numero(String clave) {
        Object valor = datos == null ? null : datos.get(clave);
        if (valor instanceof Number n) {
            return n.doubleValue();
        }
        return valor == null ? null : Double.valueOf(valor.toString());
    }

    public UUID uuid(String clave) {
        String valor = texto(clave);
        return valor == null ? null : UUID.fromString(valor);
    }
}
