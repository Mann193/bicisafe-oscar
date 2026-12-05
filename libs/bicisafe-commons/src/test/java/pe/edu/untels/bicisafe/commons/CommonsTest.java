package pe.edu.untels.bicisafe.commons;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;
import pe.edu.untels.bicisafe.commons.evento.EventoDominio;
import pe.edu.untels.bicisafe.commons.geo.Polilinea;
import pe.edu.untels.bicisafe.commons.seguridad.ClavesRsa;
import pe.edu.untels.bicisafe.commons.seguridad.ConvertidorRoles;
import pe.edu.untels.bicisafe.commons.seguridad.UsuarioActual;

class CommonsTest {

    @Test
    void polilineaIdaYVuelta() {
        List<double[]> puntos = List.of(new double[] {-12.08123, -77.04211}, new double[] {-12.10001, -77.02999},
                new double[] {-12.1, -77.03});
        List<double[]> decodificados = Polilinea.decodificar(Polilinea.codificar(puntos));
        assertThat(decodificados).hasSize(3);
        assertThat(decodificados.get(0)[0]).isEqualTo(-12.08123);
        assertThat(decodificados.get(1)[1]).isEqualTo(-77.02999);
        assertThat(Polilinea.simplificar(puntos, 2)).hasSize(2);
        assertThatThrownBy(() -> Polilinea.decodificar("_")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void correlacionAceptaSoloIdsSeguros() {
        assertThat(CorrelacionId.normalizar("abc-123")).isEqualTo("abc-123");
        assertThat(CorrelacionId.normalizar("<script>")).hasSize(36);
        assertThat(CorrelacionId.normalizar(null)).hasSize(36);
    }

    @Test
    void clavesPemIdaYVuelta() throws Exception {
        var g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        var par = g.generateKeyPair();
        String publica = ClavesRsa.aPem(par.getPublic().getEncoded(), "PUBLIC KEY");
        String privada = ClavesRsa.aPem(par.getPrivate().getEncoded(), "PRIVATE KEY");
        assertThat(ClavesRsa.leerPublica(publica.replace("\n", "\\n"))).isEqualTo(par.getPublic());
        assertThat(ClavesRsa.leerPrivada(privada).getModulus()).isEqualTo(
                ((java.security.interfaces.RSAPublicKey) par.getPublic()).getModulus());
        assertThatThrownBy(() -> ClavesRsa.leerPublica("no-es-pem")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void identidadYRolesDesdeElJwt() {
        UUID id = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject(id.toString()).claim("rol", "ADMIN")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        UsuarioActual usuario = UsuarioActual.desde(jwt);
        assertThat(usuario.id()).isEqualTo(id);
        assertThat(usuario.esAdmin()).isTrue();
        assertThat(new ConvertidorRoles().convert(jwt).getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
        Jwt servicio = Jwt.withTokenValue("t").header("alg", "RS256").subject("ms-rutas").claim("rol", "SERVICIO").build();
        assertThat(UsuarioActual.desde(servicio).id()).isNull();
        assertThat(UsuarioActual.desde(null)).isNull();
    }

    @Test
    void eventoLeeSusDatos() {
        UUID u = UUID.randomUUID();
        EventoDominio e = new EventoDominio(UUID.randomUUID(), "X", "ms", Instant.now(),
                Map.of("usuarioId", u.toString(), "latitud", -12.5, "texto", "hola", "numeroTexto", "3"));
        assertThat(e.uuid("usuarioId")).isEqualTo(u);
        assertThat(e.numero("latitud")).isEqualTo(-12.5);
        assertThat(e.numero("numeroTexto")).isEqualTo(3.0);
        assertThat(e.texto("falta")).isNull();
        assertThat(e.numero("falta")).isNull();
    }
}
