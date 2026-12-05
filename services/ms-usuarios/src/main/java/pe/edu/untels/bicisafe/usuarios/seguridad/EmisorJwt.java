package pe.edu.untels.bicisafe.usuarios.seguridad;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;
import pe.edu.untels.bicisafe.commons.seguridad.Roles;

/**
 * Firma los JWT con RS256. El token del usuario solo lleva su identificador y su rol;
 * los datos personales no viajan a los demás servicios (R5).
 */
@Component
public class EmisorJwt {

    private final JwtEncoder codificador;
    private final String idClave;
    private final String emisor;
    private final Duration vigenciaUsuario;
    private final Duration vigenciaServicio;

    public EmisorJwt(ClavesFirma claves,
                     @Value("${bicisafe.jwt.emisor:bicisafe-lima}") String emisor,
                     @Value("${bicisafe.jwt.vigencia-minutos:1440}") long vigenciaMinutos,
                     @Value("${bicisafe.jwt.vigencia-servicio-minutos:15}") long vigenciaServicioMinutos) {
        this.codificador = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(claves.claveCompleta())));
        this.idClave = claves.idClave();
        this.emisor = emisor;
        this.vigenciaUsuario = Duration.ofMinutes(vigenciaMinutos);
        this.vigenciaServicio = Duration.ofMinutes(vigenciaServicioMinutos);
    }

    public String tokenDeUsuario(UUID usuarioId, String rol) {
        return tokenDeUsuario(usuarioId, rol, null);
    }

    /** Token del usuario con su reputación al iniciar sesión (voto doble, HU-12). */
    public String tokenDeUsuario(UUID usuarioId, String rol, Integer reputacion) {
        return firmar(usuarioId.toString(), rol, reputacion, vigenciaUsuario);
    }

    public String tokenDeServicio(String nombreServicio) {
        return firmar(nombreServicio, Roles.SERVICIO, null, vigenciaServicio);
    }

    public long vigenciaUsuarioMinutos() {
        return vigenciaUsuario.toMinutes();
    }

    public long vigenciaServicioSegundos() {
        return vigenciaServicio.toSeconds();
    }

    private String firmar(String sujeto, String rol, Integer reputacion, Duration vigencia) {
        Instant ahora = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(emisor)
                .subject(sujeto)
                .id(UUID.randomUUID().toString())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(vigencia))
                .claim(Roles.CLAIM_ROL, rol);
        if (reputacion != null) {
            claims.claim(Roles.CLAIM_REPUTACION, reputacion);
        }
        JwsHeader cabecera = JwsHeader.with(SignatureAlgorithm.RS256).keyId(idClave).build();
        return codificador.encode(JwtEncoderParameters.from(cabecera, claims.build())).getTokenValue();
    }
}
