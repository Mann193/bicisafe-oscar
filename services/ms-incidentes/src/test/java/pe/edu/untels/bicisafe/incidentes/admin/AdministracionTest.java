package pe.edu.untels.bicisafe.incidentes.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pe.edu.untels.bicisafe.commons.error.ConflictoExcepcion;
import pe.edu.untels.bicisafe.commons.error.LimiteExcedidoExcepcion;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.incidentes.domain.CambioParametro;
import pe.edu.untels.bicisafe.incidentes.domain.Categoria;
import pe.edu.untels.bicisafe.incidentes.domain.Parametro;
import pe.edu.untels.bicisafe.incidentes.dto.CategoriaRequest;
import pe.edu.untels.bicisafe.incidentes.repository.CambioParametroRepository;
import pe.edu.untels.bicisafe.incidentes.repository.CategoriaRepository;
import pe.edu.untels.bicisafe.incidentes.repository.IncidenteRepository;
import pe.edu.untels.bicisafe.incidentes.repository.ParametroRepository;
import pe.edu.untels.bicisafe.incidentes.validacion.ValidadorReportes;

/** Parámetros (HU-18), categorías (HU-19), estadísticas (HU-20) y reglas previas al reporte. */
class AdministracionTest {

    static Parametro parametro(String clave, int valor, int min, int max) throws Exception {
        Constructor<Parametro> c = Parametro.class.getDeclaredConstructor();
        c.setAccessible(true);
        Parametro p = c.newInstance();
        for (var e : java.util.Map.<String, Object>of("clave", clave, "valor", valor, "valorMinimo", min,
                "valorMaximo", max, "descripcion", "d").entrySet()) {
            Field f = Parametro.class.getDeclaredField(e.getKey());
            f.setAccessible(true);
            f.set(p, e.getValue());
        }
        return p;
    }

    @Test
    void cambiarUnUmbralQuedaRegistradoYSeAplicaEnLasReglas() throws Exception {
        ParametroRepository repo = mock(ParametroRepository.class);
        CambioParametroRepository cambios = mock(CambioParametroRepository.class);
        Parametro umbral = parametro("umbral_confirmacion", 3, 2, 20);
        when(repo.findById("umbral_confirmacion")).thenReturn(Optional.of(umbral));
        ParametroService servicio = new ParametroService(repo, cambios);
        UUID admin = UUID.randomUUID();

        servicio.actualizar("umbral_confirmacion", 5, admin);

        assertThat(servicio.reglas().umbralConfirmacion()).isEqualTo(5);
        var captor = org.mockito.ArgumentCaptor.forClass(CambioParametro.class);
        verify(cambios).save(captor.capture());
        assertThat(captor.getValue().getValorAnterior()).isEqualTo(3);
        assertThat(captor.getValue().getUsuarioId()).isEqualTo(admin);
        assertThatThrownBy(() -> servicio.actualizar("umbral_confirmacion", 99, admin))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
        assertThat(servicio.valor("no_existe", 7)).isEqualTo(7);
    }

    @Test
    void categoriaDesactivadaSeConservaYNoSeRepiteElCodigo() {
        CategoriaRepository repo = mock(CategoriaRepository.class);
        CategoriaService servicio = new CategoriaService(repo);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var creada = servicio.crear(new CategoriaRequest("CHOQUE", "Choque", "car", 90, true));
        assertThat(creada.vigenciaMinutos()).isEqualTo(90);

        when(repo.existsByCodigoIgnoreCase("CHOQUE")).thenReturn(true);
        assertThatThrownBy(() -> servicio.crear(new CategoriaRequest("CHOQUE", "x", "y", 90, true)))
                .isInstanceOf(ConflictoExcepcion.class);

        Categoria bache = new Categoria("BACHE", "Bache", "c", 120);
        when(repo.findById(bache.getId())).thenReturn(Optional.of(bache));
        servicio.actualizar(bache.getId(), new CategoriaRequest("BACHE", "Bache", "c", 120, false));
        assertThat(bache.isActiva()).isFalse();
    }

    @Test
    void estadisticasPorRangoDeFechas() {
        IncidenteRepository repo = mock(IncidenteRepository.class);
        IncidenteRepository.ConteoAgrupado fila = new IncidenteRepository.ConteoAgrupado() {
            public String getClave() { return "PENDIENTE"; }
            public long getTotal() { return 4; }
        };
        when(repo.contarPorEstado(any(), any())).thenReturn(List.of(fila));
        var e = new EstadisticasIncidentesService(repo).calcular(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        assertThat(e.total()).isEqualTo(4);
        assertThatThrownBy(() -> new EstadisticasIncidentesService(repo)
                .calcular(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1)))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
    }

    @Test
    void validadorAplicaLimiteDiarioYDuplicados() {
        IncidenteRepository repo = mock(IncidenteRepository.class);
        ParametroService parametros = mock(ParametroService.class);
        when(parametros.valor(eq(ParametroService.LIMITE_REPORTES_DIARIOS), any(Integer.class))).thenReturn(10);
        when(parametros.valor(eq(ParametroService.RADIO_DUPLICADO_M), any(Integer.class))).thenReturn(50);
        ValidadorReportes validador = new ValidadorReportes(repo, parametros);
        Categoria bache = new Categoria("BACHE", "Bache", "c", 120);
        UUID autor = UUID.randomUUID();

        when(repo.countByAutorIdAndFechaCreacionGreaterThanEqual(eq(autor), any())).thenReturn(10L);
        assertThatThrownBy(() -> validador.validar(autor, bache, -12.1, -77.0, Instant.now()))
                .isInstanceOf(LimiteExcedidoExcepcion.class);

        when(repo.countByAutorIdAndFechaCreacionGreaterThanEqual(eq(autor), any())).thenReturn(2L);
        when(parametros.valor(eq(ParametroService.VENTANA_DUPLICADO_H), any(Integer.class))).thenReturn(24);
        when(repo.existeDuplicado(eq(bache.getId()), anyDouble(), anyDouble(), anyDouble(), any(), any())).thenReturn(true);
        assertThatThrownBy(() -> validador.validar(autor, bache, -12.1, -77.0, Instant.now()))
                .isInstanceOf(ConflictoExcepcion.class).hasMessageContaining("50 m").hasMessageContaining("24 horas");
    }
}
