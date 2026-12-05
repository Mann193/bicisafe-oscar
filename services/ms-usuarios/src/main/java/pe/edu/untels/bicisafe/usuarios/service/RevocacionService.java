package pe.edu.untels.bicisafe.usuarios.service;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.usuarios.domain.TokenRevocado;
import pe.edu.untels.bicisafe.usuarios.dto.TokenRevocadoResponse;
import pe.edu.untels.bicisafe.usuarios.repository.TokenRevocadoRepository;

/**
 * Cierre de sesión en el servidor (HU-02). El jti del token se guarda hasta que el token
 * vence; el gateway y los servicios descargan la lista y rechazan esos tokens.
 */
@Service
public class RevocacionService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RevocacionService.class);

    private final TokenRevocadoRepository revocados;
    private final JwtDecoder decoder;

    public RevocacionService(TokenRevocadoRepository revocados, JwtDecoder decoder) {
        this.revocados = revocados;
        this.decoder = decoder;
    }

    /** Revoca el token si es válido; un token inválido o ya vencido no necesita revocarse. */
    @Transactional
    public void cerrarSesion(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            Jwt jwt = decoder.decode(token);
            if (jwt.getId() != null && jwt.getExpiresAt() != null) {
                revocados.save(new TokenRevocado(jwt.getId(), jwt.getExpiresAt()));
            }
        } catch (JwtException e) {
            LOGGER.debug("Cierre de sesión con un token no válido: {}", e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public boolean estaRevocado(String jti) {
        return jti != null && revocados.existsById(jti);
    }

    @Transactional(readOnly = true)
    public List<TokenRevocadoResponse> vigentes() {
        return revocados.findByExpiraAfter(Instant.now()).stream()
                .map(t -> new TokenRevocadoResponse(t.getJti(), t.getExpira()))
                .toList();
    }

    /** Los tokens ya vencidos no hace falta recordarlos. */
    @Scheduled(fixedRate = 3_600_000, initialDelay = 60_000)
    @Transactional
    public void limpiar() {
        revocados.eliminarVencidos(Instant.now());
    }
}
