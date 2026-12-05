package pe.edu.untels.bicisafe.alertas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pe.edu.untels.bicisafe.alertas.domain.AlertaEnviada;
import pe.edu.untels.bicisafe.alertas.domain.Destinatario;
import pe.edu.untels.bicisafe.alertas.domain.RutaGuardada;
import pe.edu.untels.bicisafe.alertas.dto.GuardarRutaRequest;
import pe.edu.untels.bicisafe.alertas.repository.AlertaEnviadaRepository;
import pe.edu.untels.bicisafe.alertas.repository.DestinatarioRepository;
import pe.edu.untels.bicisafe.alertas.repository.RutaGuardadaRepository;
import pe.edu.untels.bicisafe.commons.error.LimiteExcedidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;

class AlertasServiciosTest {

    private final RutaGuardadaRepository rutas = mock(RutaGuardadaRepository.class);
    private final DestinatarioRepository destinatarios = mock(DestinatarioRepository.class);
    private final AlertaEnviadaRepository alertas = mock(AlertaEnviadaRepository.class);
    private final ServicioCorreo correo = mock(ServicioCorreo.class);
    private final UUID usuario = UUID.randomUUID();
    private final List<double[]> puntos = List.of(new double[] {-12.08, -77.04}, new double[] {-12.10, -77.03});

    private RutaGuardada ruta(UUID dueno) {
        return RutaGuardada.nueva(dueno, "Casa-Trabajo", "Casa", "Oficina", 2.5, 10, puntos, Instant.now());
    }

    @Test
    void guardaListaYEliminaSoloRutasPropias() {
        RutaGuardadaServiceImpl servicio = new RutaGuardadaServiceImpl(rutas, 20);
        when(rutas.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var guardada = servicio.guardar(usuario, new GuardarRutaRequest(" Casa ", null, "", 2.5, 10, puntos));
        assertThat(guardada.nombre()).isEqualTo("Casa");
        assertThat(guardada.origenNombre()).isEqualTo("Origen");
        assertThat(guardada.latDestino()).isEqualTo(-12.10);
        assertThat(guardada.alertasActivas()).isTrue();

        RutaGuardada propia = ruta(usuario);
        RutaGuardada ajena = ruta(UUID.randomUUID());
        when(rutas.findById(propia.getId())).thenReturn(Optional.of(propia));
        when(rutas.findById(ajena.getId())).thenReturn(Optional.of(ajena));
        when(rutas.findByUsuarioIdOrderByFechaCreacionDesc(usuario)).thenReturn(List.of(propia));

        assertThat(servicio.listar(usuario)).hasSize(1);
        assertThat(servicio.obtener(propia.getId(), usuario).puntos()).hasSize(2);
        assertThat(servicio.cambiarAlertas(propia.getId(), usuario, false).alertasActivas()).isFalse();
        assertThatThrownBy(() -> servicio.eliminar(ajena.getId(), usuario)).isInstanceOf(NoEncontradoExcepcion.class);
        servicio.eliminar(propia.getId(), usuario);
        verify(rutas).delete(propia);
    }

    @Test
    void validaCoordenadasYLimiteDeRutas() {
        RutaGuardadaServiceImpl servicio = new RutaGuardadaServiceImpl(rutas, 10);
        assertThatThrownBy(() -> servicio.guardar(usuario, new GuardarRutaRequest("x", null, null, 1, 1,
                List.of(new double[] {-12.0, -77.0}, new double[] {200, 0})))).isInstanceOf(SolicitudInvalidaExcepcion.class);
        when(rutas.countByUsuarioId(usuario)).thenReturn(10L);
        assertThatThrownBy(() -> servicio.guardar(usuario, new GuardarRutaRequest("x", null, null, 1, 1, puntos)))
                .isInstanceOf(LimiteExcedidoExcepcion.class).hasMessageContaining("10 rutas");
    }

    @Test
    void enviaUnCorreoPorRutaAfectadaYNoRepiteAlertas() {
        RutaGuardada r1 = ruta(usuario);
        RutaGuardada r2 = ruta(usuario);
        RutaGuardada sinCorreo = ruta(UUID.randomUUID());
        UUID incidente = UUID.randomUUID();
        when(rutas.buscarAfectadas(-12.09, -77.035, 500)).thenReturn(List.of(r1, r2, sinCorreo));
        when(destinatarios.findById(usuario)).thenReturn(Optional.of(new Destinatario(usuario, "ana@test.pe", "Ana", Instant.now())));
        when(alertas.existsByIncidenteIdAndRutaId(incidente, r2.getId())).thenReturn(true);

        int enviadas = new AlertaService(rutas, destinatarios, alertas, correo, 500, "https://bicisafe.vercel.app/")
                .notificarIncidenteConfirmado(incidente, "Bache", "Av. Arequipa", "Hueco profundo", -12.09, -77.035);

        assertThat(enviadas).isEqualTo(1);
        verify(correo).enviarAlertaIncidente("ana@test.pe", "Ana", new ServicioCorreo.AlertaIncidente("Casa-Trabajo",
                "Bache", "Av. Arequipa", "Hueco profundo", "https://bicisafe.vercel.app/?incidente=" + incidente,
                "https://bicisafe.vercel.app/?vista=perfil"));
        verify(alertas).save(any(AlertaEnviada.class));
    }

    @Test
    void correosDeCuentaYEliminacionDeDatos() {
        DestinatarioService servicio = new DestinatarioService(destinatarios, rutas, correo);
        servicio.usuarioRegistrado(usuario, "ana@test.pe", "Ana", "http://spa?token=1");
        verify(destinatarios).save(any(Destinatario.class));
        verify(correo).enviarVerificacion("ana@test.pe", "Ana", "http://spa?token=1");

        Destinatario existente = new Destinatario(usuario, "vieja@test.pe", "Ana", Instant.now());
        when(destinatarios.findById(usuario)).thenReturn(Optional.of(existente));
        servicio.recuperacionSolicitada(usuario, "nueva@test.pe", "Ana", "http://spa?resetToken=2");
        assertThat(existente.getCorreo()).isEqualTo("nueva@test.pe");
        verify(correo).enviarRecuperacion("nueva@test.pe", "Ana", "http://spa?resetToken=2");

        servicio.cuentaEliminada(usuario);
        verify(rutas).eliminarDeUsuario(usuario);
        verify(destinatarios).deleteById(usuario);
        verify(correo, never()).enviarAlertaIncidente(any(), eq("x"), any());
    }
}
