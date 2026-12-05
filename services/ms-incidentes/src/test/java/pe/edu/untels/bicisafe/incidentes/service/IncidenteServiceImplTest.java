package pe.edu.untels.bicisafe.incidentes.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.commons.error.LimiteExcedidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.NoEncontradoExcepcion;
import pe.edu.untels.bicisafe.commons.error.ProhibidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.geo.Polilinea;
import pe.edu.untels.bicisafe.incidentes.admin.ParametroService;
import pe.edu.untels.bicisafe.incidentes.domain.Categoria;
import pe.edu.untels.bicisafe.incidentes.domain.EstadoIncidente;
import pe.edu.untels.bicisafe.incidentes.domain.Incidente;
import pe.edu.untels.bicisafe.incidentes.domain.ReglasComunitarias;
import pe.edu.untels.bicisafe.incidentes.domain.ReporteAbuso;
import pe.edu.untels.bicisafe.incidentes.domain.TipoVoto;
import pe.edu.untels.bicisafe.incidentes.domain.Voto;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteRequest;
import pe.edu.untels.bicisafe.incidentes.dto.IncidenteResponse;
import pe.edu.untels.bicisafe.incidentes.evento.RegistroEventos;
import pe.edu.untels.bicisafe.incidentes.evento.TiposEvento;
import pe.edu.untels.bicisafe.incidentes.repository.CategoriaRepository;
import pe.edu.untels.bicisafe.incidentes.repository.IncidenteRepository;
import pe.edu.untels.bicisafe.incidentes.repository.ReporteAbusoRepository;
import pe.edu.untels.bicisafe.incidentes.repository.VotoRepository;
import pe.edu.untels.bicisafe.incidentes.validacion.ValidadorReportes;

class IncidenteServiceImplTest {

    private IncidenteRepository incidentes;
    private VotoRepository votos;
    private ReporteAbusoRepository abusos;
    private CategoriaRepository categorias;
    private ParametroService parametros;
    private ValidadorReportes validador;
    private RegistroEventos eventos;
    private AlmacenFotos almacen;
    private ProcesadorFoto procesador;
    private IncidenteServiceImpl servicio;
    private final Categoria bache = new Categoria("BACHE", "Bache", "circle", 120);
    private final UUID autor = UUID.randomUUID();

    @BeforeEach
    void preparar() {
        incidentes = mock(IncidenteRepository.class);
        votos = mock(VotoRepository.class);
        abusos = mock(ReporteAbusoRepository.class);
        categorias = mock(CategoriaRepository.class);
        parametros = mock(ParametroService.class);
        validador = mock(ValidadorReportes.class);
        eventos = mock(RegistroEventos.class);
        almacen = mock(AlmacenFotos.class);
        procesador = mock(ProcesadorFoto.class);
        when(parametros.reglas()).thenReturn(ReglasComunitarias.porDefecto());
        when(parametros.valor(anyString(), any(Integer.class))).thenAnswer(inv -> inv.getArgument(1));
        servicio = new IncidenteServiceImpl(incidentes, votos, abusos, categorias, parametros, validador, eventos,
                almacen, procesador);
    }

    private Incidente existente() {
        Incidente i = Incidente.reportar(bache, "Bache", "Hueco", "Av. Arequipa", "Lince", -12.09, -77.03, autor,
                Instant.now());
        when(incidentes.findById(i.getId())).thenReturn(Optional.of(i));
        return i;
    }

    private IncidenteRequest solicitud() {
        return new IncidenteRequest("bache", "Bache", "Hueco", "Av. Arequipa", "Lince", -12.09, -77.03);
    }

    @Test
    void reportaConFotoYVotoInicialDelAutor() {
        when(categorias.findByCodigoIgnoreCase("bache")).thenReturn(Optional.of(bache));
        when(procesador.normalizar(any())).thenReturn(new byte[] {9});
        when(almacen.guardar(anyString(), any())).thenAnswer(inv -> "incidentes/" + inv.getArgument(0));
        when(almacen.url(anyString())).thenReturn("https://fotos/firmada");

        IncidenteResponse r = servicio.reportar(solicitud(), new byte[] {1, 2}, autor);

        assertThat(r.estado()).isEqualTo("PENDIENTE");
        assertThat(r.confirmaciones()).isEqualTo(1);
        assertThat(r.fotoUrl()).isEqualTo("https://fotos/firmada");
        assertThat(r.esMio()).isTrue();
        verify(validador).validar(eq(autor), eq(bache), eq(-12.09), eq(-77.03), any());
        ArgumentCaptor<Voto> voto = ArgumentCaptor.forClass(Voto.class);
        verify(votos).save(voto.capture());
        assertThat(voto.getValue().getUsuarioId()).isEqualTo(autor);
        assertThat(voto.getValue().getTipo()).isEqualTo(TipoVoto.CONFIRMAR);
    }

    @Test
    void rechazaCategoriaDesactivadaYRespetaElValidador() {
        Categoria inactiva = new Categoria("VIEJA", "Vieja", "x", 60);
        inactiva.actualizar("Vieja", "x", 60, false);
        when(categorias.findByCodigoIgnoreCase("vieja")).thenReturn(Optional.of(inactiva));
        assertThatThrownBy(() -> servicio.reportar(new IncidenteRequest("vieja", "t", "d", "u", null, -12.0, -77.0),
                null, autor)).isInstanceOf(SolicitudInvalidaExcepcion.class);

        when(categorias.findByCodigoIgnoreCase("bache")).thenReturn(Optional.of(bache));
        doThrow(new LimiteExcedidoExcepcion("límite")).when(validador).validar(any(), any(), anyDouble(), anyDouble(), any());
        assertThatThrownBy(() -> servicio.reportar(solicitud(), null, autor)).isInstanceOf(LimiteExcedidoExcepcion.class);
        verify(incidentes, never()).save(any());
    }

    @Test
    void laTerceraConfirmacionPublicaLosEventosEnLaOutbox() {
        Incidente i = existente();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();

        assertThat(servicio.votar(i.getId(), TipoVoto.CONFIRMAR, b, null).estado()).isEqualTo("PENDIENTE");
        verify(eventos, never()).registrar(any(), any(), anyMap());

        IncidenteResponse r = servicio.votar(i.getId(), TipoVoto.CONFIRMAR, c, null);

        assertThat(r.estado()).isEqualTo("CONFIRMADO");
        verify(eventos).registrar(eq(TiposEvento.INCIDENTE_CONFIRMADO), eq(TiposEvento.DESTINO_ALERTAS), anyMap());
        verify(eventos).registrar(eq(TiposEvento.INCIDENTE_CONFIRMADO_POR_COMUNIDAD), eq(TiposEvento.DESTINO_USUARIOS),
                anyMap());
    }

    @Test
    void laConfirmacionDeUnUsuarioConReputacion20CuentaDoble() {
        Incidente i = existente();
        IncidenteResponse r = servicio.votar(i.getId(), TipoVoto.CONFIRMAR, UUID.randomUUID(), 20);
        assertThat(r.confirmaciones()).isEqualTo(3);
        assertThat(r.estado()).isEqualTo("CONFIRMADO");
        ArgumentCaptor<Voto> voto = ArgumentCaptor.forClass(Voto.class);
        verify(votos).save(voto.capture());
        assertThat(voto.getValue().getPeso()).isEqualTo(2);
        Incidente otro = existente();
        assertThat(servicio.votar(otro.getId(), TipoVoto.CONFIRMAR, UUID.randomUUID(), 19).confirmaciones()).isEqualTo(2);
        assertThat(servicio.votar(otro.getId(), TipoVoto.YA_NO_EXISTE, UUID.randomUUID(), 20).marcasYaNoExiste()).isEqualTo(1);
    }

    @Test
    void unUsuarioNoVotaDosVecesNiSobreIncidentesNoVigentes() {
        Incidente i = existente();
        UUID b = UUID.randomUUID();
        when(votos.existsByIncidenteIdAndUsuarioId(i.getId(), b)).thenReturn(true);
        assertThatThrownBy(() -> servicio.votar(i.getId(), TipoVoto.YA_NO_EXISTE, b, null)).isInstanceOf(ConflictoExcepcion.class);

        for (int k = 0; k < 3; k++) {
            i.marcarYaNoExiste(ReglasComunitarias.porDefecto(), Instant.now());
        }
        assertThatThrownBy(() -> servicio.votar(i.getId(), TipoVoto.CONFIRMAR, UUID.randomUUID(), null))
                .hasMessageContaining("ya no está vigente");
        assertThatThrownBy(() -> servicio.votar(UUID.randomUUID(), TipoVoto.CONFIRMAR, b, null))
                .isInstanceOf(NoEncontradoExcepcion.class);
    }

    @Test
    void tresMarcasYaNoExisteLoResuelven() {
        Incidente i = existente();
        for (int k = 0; k < 3; k++) {
            servicio.votar(i.getId(), TipoVoto.YA_NO_EXISTE, UUID.randomUUID(), null);
        }
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.RESUELTO);
    }

    @Test
    void reporteOcultadoSePublicaUnaSolaVez() {
        Incidente i = existente();
        for (int k = 0; k < 3; k++) {
            servicio.reportarAbuso(i.getId(), "FALSO", null, UUID.randomUUID());
        }
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.INVALIDO);
        verify(eventos, times(1)).registrar(eq(TiposEvento.REPORTE_OCULTADO), eq(TiposEvento.DESTINO_USUARIOS), anyMap());
        verify(abusos, times(3)).save(any(ReporteAbuso.class));
        assertThatThrownBy(() -> servicio.reportarAbuso(i.getId(), "FALSO", null, UUID.randomUUID()))
                .isInstanceOf(ConflictoExcepcion.class);
    }

    @Test
    void elAutorNoReportaSuIncidenteYNadieReportaDosVeces() {
        Incidente i = existente();
        assertThatThrownBy(() -> servicio.reportarAbuso(i.getId(), "FALSO", null, autor))
                .isInstanceOf(ProhibidoExcepcion.class);
        UUID b = UUID.randomUUID();
        when(abusos.existsByIncidenteIdAndUsuarioId(i.getId(), b)).thenReturn(true);
        assertThatThrownBy(() -> servicio.reportarAbuso(i.getId(), "DUPLICADO", "x", b))
                .isInstanceOf(ConflictoExcepcion.class);
    }

    @Test
    void listaVigentesConElVotoDelUsuario() {
        Incidente i = existente();
        UUID b = UUID.randomUUID();
        when(incidentes.findByEstadoInAndFechaExpiracionAfterOrderByFechaCreacionDesc(any(), any())).thenReturn(List.of(i));
        when(votos.findByUsuarioIdAndIncidenteIdIn(eq(b), any()))
                .thenReturn(List.of(new Voto(i.getId(), b, TipoVoto.YA_NO_EXISTE, Instant.now(), null)));
        when(abusos.incidentesReportadosPor(eq(b), any())).thenReturn(List.of(i.getId()));

        IncidenteResponse r = servicio.listarVigentes(b).get(0);
        assertThat(r.miVoto()).isEqualTo("YA_NO_EXISTE");
        assertThat(r.reportadoPorMi()).isTrue();
        assertThat(r.esMio()).isFalse();
        assertThat(servicio.listarVigentes(null).get(0).miVoto()).isNull();
        assertThat(servicio.obtener(i.getId(), null).id()).isEqualTo(i.getId());
    }

    @Test
    void historialDelAutorYExpiracion() {
        Incidente i = existente();
        when(incidentes.findByAutorIdOrderByFechaCreacionDesc(autor)).thenReturn(List.of(i));
        assertThat(servicio.listarDelAutor(autor)).hasSize(1);
        when(incidentes.findByEstadoInAndFechaExpiracionLessThanEqual(any(), any())).thenReturn(List.of());
        assertThat(servicio.expirarVencidos()).isZero();
        when(almacen.leer("a.jpg")).thenReturn(new byte[] {1});
        assertThat(servicio.leerFoto("a.jpg")).containsExactly(1);
    }

    @Test
    void buscaCercanosConElTrazadoComoLineString() {
        String polilinea = Polilinea.codificar(List.of(new double[] {-12.08, -77.04}, new double[] {-12.10, -77.03}));
        when(incidentes.buscarCercanosATrazado(anyString(), anyDouble(), any())).thenReturn(List.of());

        servicio.cercanosATrazado(polilinea, null);

        ArgumentCaptor<String> wkt = ArgumentCaptor.forClass(String.class);
        verify(incidentes).buscarCercanosATrazado(wkt.capture(), eq(150.0), any());
        assertThat(wkt.getValue()).isEqualTo("LINESTRING(-77.04 -12.08, -77.03 -12.1)");
        assertThat(servicio.cercanosATrazado("", 100.0)).isEmpty();
        assertThatThrownBy(() -> servicio.cercanosATrazado("_", 100.0)).isInstanceOf(SolicitudInvalidaExcepcion.class);
        assertThat(IncidenteServiceImpl.aWkt(List.<double[]>of(new double[] {-12.0, -77.0}))).isEqualTo("POINT(-77.0 -12.0)");
    }
}
