package pe.edu.untels.bicisafe.commons.seguridad;

import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Convierte el claim {@code rol} del JWT en la autoridad {@code ROLE_<rol>} de Spring Security. */
public class ConvertidorRoles implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String rol = jwt.getClaimAsString(Roles.CLAIM_ROL);
        List<SimpleGrantedAuthority> autoridades = rol == null
                ? List.of()
                : List.of(new SimpleGrantedAuthority("ROLE_" + rol));
        return new JwtAuthenticationToken(jwt, autoridades, jwt.getSubject());
    }
}
