package pe.edu.untels.bicisafe.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import pe.edu.untels.bicisafe.commons.error.NoAutenticadoExcepcion;
import pe.edu.untels.bicisafe.commons.error.ProhibidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.usuarios.domain.TokenRecuperacion;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;
import pe.edu.untels.bicisafe.usuarios.dto.RespuestaAutenticacion;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudLogin;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRecuperarPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRestablecerPassword;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudTokenServicio;
import pe.edu.untels.bicisafe.usuarios.evento.RegistroEventos;
import pe.edu.untels.bicisafe.usuarios.evento.TiposEvento;
import pe.edu.untels.bicisafe.usuarios.repository.TokenRecuperacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;
import pe.edu.untels.bicisafe.usuarios.seguridad.ClavesFirma;
import pe.edu.untels.bicisafe.usuarios.seguridad.EmisorJwt;

class ServicioAutenticacionImplTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UsuarioRepository usuarios;
    private TokenRecuperacionRepository tokens;
    private RegistroEventos eventos;
    private ClavesFirma claves;
    private ServicioAutenticacionImpl servicio;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        tokens = mock(TokenRecuperacionRepository.class);
        eventos = mock(RegistroEventos.class);
        claves = new ClavesFirma("", "", "k1");
        servicio = new ServicioAutenticacionImpl(usuarios, tokens, encoder, new EmisorJwt(claves, "bicisafe-lima", 1440, 15),
                claves, eventos, new EnlacesFrontend("http://spa"), "secreto", Set.of("ms-rutas"));
    }

    private Usuario activo() {
        Usuario u = Usuario.nuevoPendiente("ana@test.pe", encoder.encode("clave1234"), "Ana");
        u.activar(Instant.now());
        return u;
    }

    @Test
    void loginCorrectoDevuelveJwtRs256ConRolYSinDatosPersonales() {
        Usuario usuario = activo();
        when(usuarios.findByCorreoIgnoreCase("ana@test.pe")).thenReturn(Optional.of(usuario));

        RespuestaAutenticacion respuesta = servicio.iniciarSesion(new SolicitudLogin("ANA@test.pe", "clave1234"));

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(claves.publica()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("bicisafe-lima"));
        var jwt = decoder.decode(respuesta.token());
        assertThat(jwt.getHeaders()).containsEntry("alg", "RS256");
        assertThat(jwt.getSubject()).isEqualTo(usuario.getId().toString());
        assertThat(jwt.getClaimAsString("rol")).isEqualTo("CICLISTA");
        assertThat(((Number) jwt.getClaim("reputacion")).intValue()).isEqualTo(15);
        assertThat(jwt.getClaims()).doesNotContainKeys("correo", "email");
        assertThat(respuesta.expiracionMinutos()).isEqualTo(1440);
    }

    @Test
    void credencialesIncorrectasDanMensajeGenerico() {
        when(usuarios.findByCorreoIgnoreCase("ana@test.pe")).thenReturn(Optional.of(activo()));
        when(usuarios.findByCorreoIgnoreCase("x@test.pe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.iniciarSesion(new SolicitudLogin("ana@test.pe", "mala")))
                .isInstanceOf(NoAutenticadoExcepcion.class).hasMessage("Correo o contraseña incorrectos.");
        assertThatThrownBy(() -> servicio.iniciarSesion(new SolicitudLogin("x@test.pe", "clave1234")))
                .isInstanceOf(NoAutenticadoExcepcion.class).hasMessage("Correo o contraseña incorrectos.");
    }

    @Test
    void cuentaPendienteNoPuedeIniciarSesion() {
        Usuario pendiente = Usuario.nuevoPendiente("ana@test.pe", encoder.encode("clave1234"), "Ana");
        when(usuarios.findByCorreoIgnoreCase("ana@test.pe")).thenReturn(Optional.of(pendiente));
        assertThatThrownBy(() -> servicio.iniciarSesion(new SolicitudLogin("ana@test.pe", "clave1234")))
                .isInstanceOf(ProhibidoExcepcion.class);
    }

    @Test
    void recuperacionPublicaEventoSoloSiElCorreoExiste() {
        when(usuarios.findByCorreoIgnoreCase("ana@test.pe")).thenReturn(Optional.of(activo()));
        when(usuarios.findByCorreoIgnoreCase("nadie@test.pe")).thenReturn(Optional.empty());

        servicio.solicitarRecuperacion(new SolicitudRecuperarPassword("nadie@test.pe"));
        verify(eventos, never()).registrar(any(), any(), anyMap());

        servicio.solicitarRecuperacion(new SolicitudRecuperarPassword("ana@test.pe"));
        verify(tokens).save(any(TokenRecuperacion.class));
        verify(eventos).registrar(eq(TiposEvento.RECUPERACION_SOLICITADA), eq(TiposEvento.DESTINO_ALERTAS), anyMap());
    }

    @Test
    void restableceLaContrasenaConTokenVigenteUnaSolaVez() {
        Usuario usuario = activo();
        TokenRecuperacion token = TokenRecuperacion.generar(usuario, Instant.now());
        when(tokens.findByToken("t")).thenReturn(Optional.of(token));

        servicio.restablecerPassword(new SolicitudRestablecerPassword("t", "nueva12345"));

        assertThat(encoder.matches("nueva12345", usuario.getHashPassword())).isTrue();
        assertThatThrownBy(() -> servicio.restablecerPassword(new SolicitudRestablecerPassword("t", "otra12345")))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
    }

    @Test
    void tokenDeRecuperacionVenceA15Minutos() {
        TokenRecuperacion token = TokenRecuperacion.generar(activo(), Instant.now().minusSeconds(16 * 60));
        when(tokens.findByToken("t")).thenReturn(Optional.of(token));
        when(tokens.findByToken("x")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.restablecerPassword(new SolicitudRestablecerPassword("t", "nueva12345")))
                .hasMessageContaining("15 minutos");
        assertThatThrownBy(() -> servicio.restablecerPassword(new SolicitudRestablecerPassword("x", "nueva12345")))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
    }

    @Test
    void emiteTokenDeServicioSoloConSecretoYServicioValidos() {
        var respuesta = servicio.emitirTokenServicio(new SolicitudTokenServicio("ms-rutas", "secreto"));
        var jwt = NimbusJwtDecoder.withPublicKey(claves.publica()).build().decode(respuesta.token());
        assertThat(jwt.getClaimAsString("rol")).isEqualTo("SERVICIO");
        assertThat(respuesta.expiraEnSegundos()).isEqualTo(900);

        assertThatThrownBy(() -> servicio.emitirTokenServicio(new SolicitudTokenServicio("ms-rutas", "otro")))
                .isInstanceOf(NoAutenticadoExcepcion.class);
        assertThatThrownBy(() -> servicio.emitirTokenServicio(new SolicitudTokenServicio("intruso", "secreto")))
                .isInstanceOf(NoAutenticadoExcepcion.class);
    }

    @Test
    void publicaLaClavePublicaEnJwks() {
        assertThat(servicio.clavePublica()).containsKey("keys");
        assertThat(servicio.clavePublica().toString()).doesNotContain("\"d\"");
    }
}
