package pe.edu.untels.bicisafe.usuarios.dto;

public record RespuestaAutenticacion(String token, String tipoToken, long expiracionMinutos, RespuestaUsuario usuario) {
}
