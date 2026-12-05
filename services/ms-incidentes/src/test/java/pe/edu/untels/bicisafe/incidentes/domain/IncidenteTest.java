package pe.edu.untels.bicisafe.incidentes.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Máquina de estados de la validación comunitaria (HU-11 a HU-15). */
class IncidenteTest {

    private final ReglasComunitarias reglas = ReglasComunitarias.porDefecto();
    private final Categoria bache = new Categoria("BACHE", "Bache", "circle", 120);
    private final Instant t0 = Instant.parse("2026-12-01T15:00:00Z");

    private Incidente nuevo() {
        return Incidente.reportar(bache, "Bache", "Hueco", "Av. Arequipa", "Lince", -12.09, -77.03, UUID.randomUUID(), t0);
    }

    @Test
    void nuevoReporteQuedaPendienteConLaConfirmacionDelAutorYVence2HorasDespues() {
        Incidente i = nuevo();
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.PENDIENTE);
        assertThat(i.getConfirmaciones()).isEqualTo(1);
        assertThat(i.getFechaExpiracion()).isEqualTo(t0.plus(Duration.ofHours(2)));
        assertThat(i.getLatitud()).isEqualTo(-12.09);
        assertThat(i.getLongitud()).isEqualTo(-77.03);
    }

    @Test
    void tresConfirmacionesLoConfirmanYLaVigenciaPasaA6HorasDesdeLaUltima() {
        Incidente i = nuevo();
        assertThat(i.confirmar(reglas, t0.plusSeconds(60))).isFalse();
        Instant tercera = t0.plusSeconds(600);
        assertThat(i.confirmar(reglas, tercera)).isTrue();
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.CONFIRMADO);
        assertThat(i.getFechaExpiracion()).isEqualTo(tercera.plus(Duration.ofHours(6)));
        Instant cuarta = t0.plusSeconds(3600);
        assertThat(i.confirmar(reglas, cuarta)).isFalse();
        assertThat(i.getFechaExpiracion()).isEqualTo(cuarta.plus(Duration.ofHours(6)));
    }

    @Test
    void laVigenciaDelConfirmadoDependeDeLaCategoria() {
        Categoria obra = new Categoria("OBRAS", "Obra", "c", 240);
        Incidente i = Incidente.reportar(obra, "Obra", "d", "u", null, -12.09, -77.03, UUID.randomUUID(), t0);
        assertThat(i.getFechaExpiracion()).isEqualTo(t0.plus(Duration.ofHours(4)));
        assertThat(i.confirmar(reglas, t0, 2)).isTrue();
        assertThat(i.getConfirmaciones()).isEqualTo(3);
        assertThat(i.getFechaExpiracion()).isEqualTo(t0.plus(Duration.ofHours(12)));
        assertThat(reglas.pesoConfirmacion(20)).isEqualTo(2);
        assertThat(reglas.pesoConfirmacion(19)).isEqualTo(1);
        assertThat(reglas.pesoConfirmacion(null)).isEqualTo(1);
    }

    @Test
    void votosEnConflictoLoPonenEnDisputaYTresMarcasLoResuelven() {
        Incidente i = nuevo();
        i.confirmar(reglas, t0);
        assertThat(i.marcarYaNoExiste(reglas, t0)).isFalse();
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.EN_DISPUTA);
        i.marcarYaNoExiste(reglas, t0);
        assertThat(i.marcarYaNoExiste(reglas, t0.plusSeconds(5))).isTrue();
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.RESUELTO);
        assertThat(i.estaVigente(t0.plusSeconds(10))).isFalse();
    }

    @Test
    void tresReportesDeAbusoLoInvalidanUnaSolaVez() {
        Incidente i = nuevo();
        assertThat(i.reportarAbuso(reglas, t0)).isFalse();
        assertThat(i.reportarAbuso(reglas, t0)).isFalse();
        assertThat(i.reportarAbuso(reglas, t0)).isTrue();
        assertThat(i.reportarAbuso(reglas, t0)).isFalse();
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.INVALIDO);
    }

    @Test
    void expiraSoloCuandoVenceSuVigencia() {
        Incidente i = nuevo();
        assertThat(i.expirarSiVencio(t0.plus(Duration.ofMinutes(119)))).isFalse();
        assertThat(i.estaVigente(t0.plus(Duration.ofMinutes(119)))).isTrue();
        assertThat(i.estaVigente(t0.plus(Duration.ofMinutes(121)))).isFalse();
        assertThat(i.expirarSiVencio(t0.plus(Duration.ofMinutes(121)))).isTrue();
        assertThat(i.getEstado()).isEqualTo(EstadoIncidente.EXPIRADO);
    }

    @Test
    void umbralesConfigurablesSeRespetan() {
        Incidente i = nuevo();
        ReglasComunitarias cinco = new ReglasComunitarias(5, 3, 3, 3, 20);
        i.confirmar(cinco, t0);
        i.confirmar(cinco, t0);
        assertThat(i.getEstado()).isNotEqualTo(EstadoIncidente.CONFIRMADO);
        i.confirmar(cinco, t0);
        assertThat(i.confirmar(cinco, t0)).isTrue();
    }
}
