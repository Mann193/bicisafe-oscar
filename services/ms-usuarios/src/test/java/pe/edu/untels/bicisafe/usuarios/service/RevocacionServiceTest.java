package pe.edu.untels.bicisafe.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import pe.edu.untels.bicisafe.usuarios.domain.TokenRevocado;
import pe.edu.untels.bicisafe.usuarios.repository.TokenRevocadoRepository;
import pe.edu.untels.bicisafe.usuarios.seguridad.ClavesFirma;
import pe.edu.untels.bicisafe.usuarios.seguridad.EmisorJwt;

/** HU-02: al cerrar sesión, el backend invalida el token hasta su vencimiento. */
class RevocacionServiceTest {

    private final TokenRevocadoRepository repo = mock(TokenRevocadoRepository.class);
    private final ClavesFirma claves = new ClavesFirma("", "", "k");
    private final EmisorJwt emisor = new EmisorJwt(claves, "bicisafe-lima", 1440, 15);
    private final RevocacionService servicio = new RevocacionService(repo,
            NimbusJwtDecoder.withPublicKey(claves.publica()).build());

    @Test
    void guardaElJtiDelTokenHastaQueVenza() {
        servicio.cerrarSesion(emisor.tokenDeUsuario(UUID.randomUUID(), "CICLISTA"));
        ArgumentCaptor<TokenRevocado> captor = ArgumentCaptor.forClass(TokenRevocado.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().getJti()).isNotBlank();
        assertThat(captor.getValue().getExpira()).isAfter(Instant.now().plusSeconds(23 * 3600));
    }

    @Test
    void ignoraTokensInvalidosOVacios() {
        servicio.cerrarSesion("no.es.jwt");
        servicio.cerrarSesion(null);
        verify(repo, never()).save(any());
    }

    @Test
    void listaSoloLosVigentesYLimpiaLosVencidos() {
        when(repo.findByExpiraAfter(any())).thenReturn(List.of(new TokenRevocado("abc", Instant.now().plusSeconds(60))));
        assertThat(servicio.vigentes()).extracting("jti").containsExactly("abc");
        when(repo.existsById("abc")).thenReturn(true);
        assertThat(servicio.estaRevocado("abc")).isTrue();
        assertThat(servicio.estaRevocado(null)).isFalse();
        servicio.limpiar();
        verify(repo).eliminarVencidos(any());
    }
}
