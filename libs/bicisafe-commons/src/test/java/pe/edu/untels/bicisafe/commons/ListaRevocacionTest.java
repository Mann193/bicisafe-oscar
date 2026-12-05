package pe.edu.untels.bicisafe.commons;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import pe.edu.untels.bicisafe.commons.seguridad.ListaRevocacion;
import pe.edu.untels.bicisafe.commons.seguridad.ValidadorRevocacion;

/** HU-02: los servicios rechazan los tokens que ms-usuarios marcó como cerrados. */
class ListaRevocacionTest {

    @Test
    void descargaLaListaYRechazaLosTokensCerrados() throws Exception {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/api/v1/auth/revocados", intercambio -> {
            byte[] cuerpo = "[{\"jti\":\"cerrado\",\"expira\":\"2030-01-01T00:00:00Z\"}]".getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(200, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        servidor.start();
        String uri = "http://127.0.0.1:" + servidor.getAddress().getPort() + "/api/v1/auth/revocados";
        try (ListaRevocacion lista = new ListaRevocacion(uri, Duration.ofHours(1))) {
            lista.actualizar();
            assertThat(lista.estaRevocado("cerrado")).isTrue();
            assertThat(lista.estaRevocado("abierto")).isFalse();

            ValidadorRevocacion validador = new ValidadorRevocacion(lista::estaRevocado);
            assertThat(validador.validate(jwt("cerrado")).hasErrors()).isTrue();
            assertThat(validador.validate(jwt("abierto")).hasErrors()).isFalse();
        } finally {
            servidor.stop(0);
        }
    }

    @Test
    void siMsUsuariosNoRespondeConservaLaUltimaLista() {
        try (ListaRevocacion lista = new ListaRevocacion("http://127.0.0.1:1/revocados", Duration.ofHours(1))) {
            lista.actualizar();
            assertThat(lista.estaRevocado("x")).isFalse();
        }
    }

    private static Jwt jwt(String jti) {
        return Jwt.withTokenValue("t").header("alg", "RS256").jti(jti).subject("s")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }
}
