package pe.edu.untels.bicisafe.gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import pe.edu.untels.bicisafe.commons.correlacion.CorrelacionId;
import pe.edu.untels.bicisafe.commons.seguridad.ClavesRsa;

/**
 * API Gateway (AD-02, AD-05): enruta por prefijo, valida el JWT RS256 y el rol en el borde,
 * aplica CORS, el límite de peticiones y el ID de correlación. Los servicios de destino
 * apuntan a un puerto cerrado para comprobar la respuesta 503 cuando un servicio no responde.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayTest {

    private static final KeyPair CLAVES = generar();
    private static final KeyPair OTRAS_CLAVES = generar();
    private static final com.sun.net.httpserver.HttpServer REVOCADOS = servidorRevocados();

    private static com.sun.net.httpserver.HttpServer servidorRevocados() {
        try {
            var servidor = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext("/revocados", intercambio -> {
                byte[] cuerpo = "[{\"jti\":\"sesion-cerrada\"}]".getBytes();
                intercambio.sendResponseHeaders(200, cuerpo.length);
                intercambio.getResponseBody().write(cuerpo);
                intercambio.close();
            });
            servidor.start();
            return servidor;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @LocalServerPort
    private int puerto;
    private WebTestClient cliente;

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("bicisafe.jwt.clave-publica", () -> ClavesRsa.aPem(CLAVES.getPublic().getEncoded(), "PUBLIC KEY"));
        registro.add("bicisafe.limite.rutas-por-minuto", () -> "3");
        registro.add("bicisafe.jwt.revocados-uri",
                () -> "http://127.0.0.1:" + REVOCADOS.getAddress().getPort() + "/revocados");
        registro.add("bicisafe.cors.origenes", () -> "https://bicisafe.vercel.app");
        for (String servicio : new String[] {"USUARIOS", "RUTAS", "INCIDENTES", "ALERTAS"}) {
            registro.add("MS_" + servicio + "_URL", () -> "http://127.0.0.1:1");
        }
    }

    @BeforeEach
    void preparar() {
        cliente = WebTestClient.bindToServer().baseUrl("http://localhost:" + puerto).build();
    }

    private static KeyPair generar() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(2048);
            return g.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String token(String rol, KeyPair claves) throws Exception {
        return token(rol, claves, UUID.randomUUID().toString());
    }

    private static String token(String rol, KeyPair claves, String jti) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().subject(UUID.randomUUID().toString()).issuer("bicisafe-lima")
                .jwtID(jti)
                .claim("rol", rol).issueTime(new Date()).expirationTime(Date.from(Instant.now().plusSeconds(600))).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(claves.getPrivate()));
        return jwt.serialize();
    }

    @Test
    void rutaPublicaPasaLaSeguridadYSiElServicioNoRespondeDevuelve503ConCorrelacion() {
        cliente.get().uri("/api/v1/incidentes").exchange()
                .expectStatus().isEqualTo(503)
                .expectHeader().exists(CorrelacionId.ENCABEZADO)
                .expectBody().jsonPath("$.mensaje").value(m -> org.assertj.core.api.Assertions.assertThat(m.toString())
                        .contains("no está disponible"));
    }

    @Test
    void sinTokenNoSePuedeReportarNiVerRutasGuardadas() {
        cliente.post().uri("/api/v1/incidentes").exchange().expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.mensaje").isEqualTo("Debes iniciar sesión para acceder a este recurso.");
        cliente.get().uri("/api/v1/rutas-guardadas").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void validaFirmaYRol() throws Exception {
        cliente.get().uri("/api/v1/rutas-guardadas").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CICLISTA", OTRAS_CLAVES))
                .exchange().expectStatus().isUnauthorized();
        cliente.get().uri("/api/v1/admin/parametros").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CICLISTA", CLAVES))
                .exchange().expectStatus().isForbidden();
        cliente.get().uri("/api/v1/admin/parametros").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ADMIN", CLAVES))
                .exchange().expectStatus().isEqualTo(503);
        cliente.get().uri("/api/v1/rutas-guardadas").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CICLISTA", CLAVES))
                .exchange().expectStatus().isEqualTo(503);
    }

    @Test
    void rechazaTokensCerradosConLogout() throws Exception {
        Thread.sleep(500);
        cliente.get().uri("/api/v1/rutas-guardadas")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CICLISTA", CLAVES, "sesion-cerrada"))
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void lasRutasInternasNoSeExponen() throws Exception {
        cliente.get().uri("/api/v1/incidentes/cercanos?ruta=x")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("SERVICIO", CLAVES))
                .exchange().expectStatus().isForbidden();
        cliente.post().uri("/eventos").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("SERVICIO", CLAVES))
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void corsSoloParaLaSpa() {
        cliente.options().uri("/api/v1/rutas")
                .header("Origin", "https://bicisafe.vercel.app")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "https://bicisafe.vercel.app");
        cliente.options().uri("/api/v1/rutas")
                .header("Origin", "https://otro-sitio.com")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void limitaElCalculoDeRutasPorMinuto() {
        String ip = "10.9.9." + (int) (Math.random() * 200);
        for (int i = 0; i < 3; i++) {
            cliente.get().uri("/api/v1/rutas?latOrigen=1").header("X-Forwarded-For", ip).exchange()
                    .expectStatus().isEqualTo(503);
        }
        cliente.get().uri("/api/v1/rutas?latOrigen=1").header("X-Forwarded-For", ip).exchange()
                .expectStatus().isEqualTo(429)
                .expectHeader().valueEquals("Retry-After", "60");
    }
}
