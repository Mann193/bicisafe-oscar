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

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.usuarios.domain.EstadoUsuario;
import pe.edu.untels.bicisafe.usuarios.domain.TokenVerificacion;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;
import pe.edu.untels.bicisafe.usuarios.dto.SolicitudRegistro;
import pe.edu.untels.bicisafe.usuarios.evento.RegistroEventos;
import pe.edu.untels.bicisafe.usuarios.evento.TiposEvento;
import pe.edu.untels.bicisafe.usuarios.repository.TokenVerificacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;

class ServicioRegistroImplTest {

    private UsuarioRepository usuarios;
    private TokenVerificacionRepository tokens;
    private RegistroEventos eventos;
    private ServicioRegistroImpl servicio;

    @BeforeEach
    void preparar() {
        usuarios = mock(UsuarioRepository.class);
        tokens = mock(TokenVerificacionRepository.class);
        eventos = mock(RegistroEventos.class);
        servicio = new ServicioRegistroImpl(usuarios, tokens, new BCryptPasswordEncoder(4), eventos,
                new EnlacesFrontend("http://localhost:3000"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void registraLaCuentaPendienteYPublicaUsuarioRegistrado() {
        when(usuarios.existsByCorreoIgnoreCase("ana@test.pe")).thenReturn(false);

        servicio.registrar(new SolicitudRegistro(" Ana@Test.pe ", "clave1234", " Ana "));

        ArgumentCaptor<Usuario> usuario = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(usuario.capture());
        assertThat(usuario.getValue().getCorreo()).isEqualTo("ana@test.pe");
        assertThat(usuario.getValue().getNombre()).isEqualTo("Ana");
        assertThat(usuario.getValue().getEstado()).isEqualTo(EstadoUsuario.PENDIENTE_VERIFICACION);
        assertThat(usuario.getValue().getHashPassword()).startsWith("$2");
        ArgumentCaptor<Map<String, Object>> datos = ArgumentCaptor.forClass(Map.class);
        verify(eventos).registrar(eq(TiposEvento.USUARIO_REGISTRADO), eq(TiposEvento.DESTINO_ALERTAS), datos.capture());
        assertThat(datos.getValue().get("enlace").toString()).startsWith("http://localhost:3000?token=");
        assertThat(datos.getValue()).containsEntry("correo", "ana@test.pe");
    }

    @Test
    void rechazaCorreoDuplicado() {
        when(usuarios.existsByCorreoIgnoreCase("ana@test.pe")).thenReturn(true);
        assertThatThrownBy(() -> servicio.registrar(new SolicitudRegistro("ana@test.pe", "clave1234", "Ana")))
                .isInstanceOf(ConflictoExcepcion.class);
        verify(eventos, never()).registrar(any(), any(), anyMap());
    }

    @Test
    void verificaElCorreoUnaSolaVez() {
        Usuario usuario = Usuario.nuevoPendiente("ana@test.pe", "h", "Ana");
        TokenVerificacion token = TokenVerificacion.generar(usuario, Instant.now());
        when(tokens.findByToken("t")).thenReturn(Optional.of(token));

        servicio.verificarCorreo("t");

        assertThat(usuario.estaActivo()).isTrue();
        assertThat(token.estaUsado()).isTrue();
        assertThatThrownBy(() -> servicio.verificarCorreo("t")).isInstanceOf(SolicitudInvalidaExcepcion.class);
    }

    @Test
    void rechazaTokenVencidoOInexistente() throws Exception {
        Usuario usuario = Usuario.nuevoPendiente("ana@test.pe", "h", "Ana");
        TokenVerificacion token = TokenVerificacion.generar(usuario, Instant.now().minusSeconds(90_000));
        when(tokens.findByToken("viejo")).thenReturn(Optional.of(token));
        when(tokens.findByToken("nada")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.verificarCorreo("viejo")).hasMessageContaining("expiró");
        assertThatThrownBy(() -> servicio.verificarCorreo("nada")).isInstanceOf(SolicitudInvalidaExcepcion.class);
        assertThat(usuario.estaActivo()).isFalse();
    }

    static void asignar(Object objeto, String campo, Object valor) throws Exception {
        Field f = objeto.getClass().getDeclaredField(campo);
        f.setAccessible(true);
        f.set(objeto, valor);
    }
}
