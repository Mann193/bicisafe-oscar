package pe.edu.untels.bicisafe.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.usuarios.domain.EstadoUsuario;
import pe.edu.untels.bicisafe.usuarios.domain.RolUsuario;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;
import pe.edu.untels.bicisafe.usuarios.evento.RegistroEventos;
import pe.edu.untels.bicisafe.usuarios.evento.TiposEvento;
import pe.edu.untels.bicisafe.usuarios.repository.TokenRecuperacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.TokenVerificacionRepository;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;

class ServicioPerfilYReputacionTest {

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final RegistroEventos eventos = mock(RegistroEventos.class);
    private final TokenVerificacionRepository tv = mock(TokenVerificacionRepository.class);
    private final TokenRecuperacionRepository tr = mock(TokenRecuperacionRepository.class);

    @Test
    void obtieneYEditaElNombreVisible() {
        Usuario u = Usuario.nuevoPendiente("ana@test.pe", "h", "Ana");
        when(usuarios.findById(u.getId())).thenReturn(Optional.of(u));
        ServicioPerfilImpl servicio = new ServicioPerfilImpl(usuarios, tv, tr, eventos);

        assertThat(servicio.obtener(u.getId()).nombre()).isEqualTo("Ana");
        assertThat(servicio.actualizarNombre(u.getId(), "  Ana María ").nombre()).isEqualTo("Ana María");
        UUID otro = UUID.randomUUID();
        assertThatThrownBy(() -> servicio.obtener(otro)).isInstanceOf(NoEncontradoExcepcion.class);
    }

    @Test
    void eliminarCuentaBorraDatosYAvisaAMsAlertas() {
        Usuario u = Usuario.nuevoPendiente("ana@test.pe", "h", "Ana");
        when(usuarios.findById(u.getId())).thenReturn(Optional.of(u));
        new ServicioPerfilImpl(usuarios, tv, tr, eventos).eliminarCuenta(u.getId());

        verify(tv).eliminarDeUsuario(u.getId());
        verify(tr).eliminarDeUsuario(u.getId());
        verify(usuarios).delete(u);
        verify(eventos).registrar(eq(TiposEvento.CUENTA_ELIMINADA), eq(TiposEvento.DESTINO_ALERTAS),
                eq(Map.of("usuarioId", u.getId().toString())));
    }

    @Test
    void reputacionSeMantieneEntre0Y20() {
        Usuario u = Usuario.nuevoPendiente("ana@test.pe", "h", "Ana");
        when(usuarios.findById(u.getId())).thenReturn(Optional.of(u));
        ReputacionService reputacion = new ReputacionService(usuarios);

        for (int i = 0; i < 5; i++) {
            reputacion.penalizarReporteOcultado(u.getId());
        }
        assertThat(u.getReputacion()).isZero();
        for (int i = 0; i < 15; i++) {
            reputacion.premiarReporteConfirmado(u.getId(), 2);
        }
        assertThat(u.getReputacion()).isEqualTo(20);
        reputacion.premiarReporteConfirmado(u.getId(), -7);
        assertThat(u.getReputacion()).isEqualTo(20);
        reputacion.penalizarReporteOcultado(null);
        reputacion.penalizarReporteOcultado(UUID.randomUUID());
    }

    @Test
    void estadisticasAgrupanReputacionYRegistros() {
        when(usuarios.count()).thenReturn(3L);
        when(usuarios.countByEstado(EstadoUsuario.ACTIVO)).thenReturn(2L);
        when(usuarios.countByEstado(EstadoUsuario.PENDIENTE_VERIFICACION)).thenReturn(1L);
        when(usuarios.promedioReputacion(EstadoUsuario.ACTIVO)).thenReturn(12.345);
        when(usuarios.reputaciones(EstadoUsuario.ACTIVO)).thenReturn(List.of(3, 20));
        when(usuarios.fechasRegistro()).thenReturn(List.of(Instant.parse("2026-11-20T12:00:00Z"),
                Instant.parse("2026-12-02T12:00:00Z"), Instant.parse("2026-12-03T12:00:00Z")));

        var e = new EstadisticasUsuariosService(usuarios).calcular();

        assertThat(e.totalUsuarios()).isEqualTo(3);
        assertThat(e.reputacionPromedio()).isEqualTo(12.3);
        assertThat(e.distribucionReputacion()).extracting("total").containsExactly(1L, 0L, 0L, 1L);
        assertThat(e.registrosPorMes()).extracting("clave").containsExactly("2026-11", "2026-12");
    }

    @Test
    void creaElAdministradorSoloUnaVez() {
        InicializadorAdministrador inicializador = new InicializadorAdministrador(usuarios, new BCryptPasswordEncoder(4),
                "admin@bicisafe.pe", "Admin12345");
        when(usuarios.existsByCorreoIgnoreCase("admin@bicisafe.pe")).thenReturn(false);
        inicializador.run(new DefaultApplicationArguments());
        var captor = org.mockito.ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        assertThat(captor.getValue().getRol()).isEqualTo(RolUsuario.ADMIN);
        assertThat(captor.getValue().estaActivo()).isTrue();

        new InicializadorAdministrador(usuarios, new BCryptPasswordEncoder(4), "", "").run(new DefaultApplicationArguments());
    }
}
