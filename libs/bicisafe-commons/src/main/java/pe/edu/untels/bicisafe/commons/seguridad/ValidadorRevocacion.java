package pe.edu.untels.bicisafe.commons.seguridad;

import java.util.function.Predicate;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** Rechaza los JWT cuyo identificador (jti) fue revocado al cerrar sesión (HU-02). */
public class ValidadorRevocacion implements OAuth2TokenValidator<Jwt> {

    private final Predicate<String> revocado;

    public ValidadorRevocacion(Predicate<String> revocado) {
        this.revocado = revocado;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (revocado.test(jwt.getId())) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "La sesión fue cerrada.", null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}
