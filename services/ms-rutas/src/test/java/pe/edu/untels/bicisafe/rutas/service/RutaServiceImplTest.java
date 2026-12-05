package pe.edu.untels.bicisafe.rutas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;
import pe.edu.untels.bicisafe.commons.geo.Polilinea;
import pe.edu.untels.bicisafe.rutas.domain.Lugar;
import pe.edu.untels.bicisafe.rutas.domain.Punto;
import pe.edu.untels.bicisafe.rutas.domain.PuntoElevacion;
import pe.edu.untels.bicisafe.rutas.domain.Ruta;
import pe.edu.untels.bicisafe.rutas.dto.IncidenteCercano;

class RutaServiceImplTest {

    private final ProveedorRutas proveedor = mock(ProveedorRutas.class);
    private final ProveedorIncidentes incidentes = mock(ProveedorIncidentes.class);
    private final RutaServiceImpl servicio = new RutaServiceImpl(proveedor, incidentes, 6, 150);

    private Ruta ruta() {
        return new Ruta(List.of(new Punto(-12.08, -77.04, 100.0), new Punto(-12.10, -77.03, 120.0)), 2.456, 10, 20.04, 0,
                List.of(new PuntoElevacion(0, 100, -12.08, -77.04)));
    }

    @Test
    void entregaLaRutaConLosIncidentesEnUnaSolaConsulta() {
        when(proveedor.calcularRutaCiclista(any(), any())).thenReturn(ruta());
        IncidenteCercano incidente = new IncidenteCercano(null, null, "Bache", "", "", -12.09, -77.035, null, "PENDIENTE", 1,
                3, 5L, 100L, null);
        when(incidentes.cercanos(anyString(), eq(150.0)))
                .thenReturn(new ProveedorIncidentes.ResultadoIncidentes(List.of(incidente), true));

        var r = servicio.calcular(-12.08, -77.04, -12.10, -77.03);

        assertThat(r.distanciaKm()).isEqualTo(2.5);
        assertThat(r.elevacionGanadaMetros()).isEqualTo(20.0);
        assertThat(r.incidentes()).hasSize(1);
        assertThat(r.incidentesDisponibles()).isTrue();
        assertThat(r.aviso()).isNull();
        ArgumentCaptor<String> polilinea = ArgumentCaptor.forClass(String.class);
        verify(incidentes).cercanos(polilinea.capture(), eq(150.0));
        assertThat(Polilinea.decodificar(polilinea.getValue())).hasSize(2);
    }

    @Test
    void siMsIncidentesFallaLaRutaSaleConAviso() {
        when(proveedor.calcularRutaCiclista(any(), any())).thenReturn(ruta());
        when(incidentes.cercanos(anyString(), anyDouble())).thenReturn(ProveedorIncidentes.ResultadoIncidentes.noDisponible());

        var r = servicio.calcular(-12.08, -77.04, -12.10, -77.03);

        assertThat(r.puntoRecorrido()).hasSize(2);
        assertThat(r.incidentesDisponibles()).isFalse();
        assertThat(r.aviso()).isEqualTo(RutaServiceImpl.AVISO_SIN_INCIDENTES);
    }

    @Test
    void origenYDestinoIgualesSeRechazan() {
        assertThatThrownBy(() -> servicio.calcular(-12.08, -77.04, -12.0801, -77.0401))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
        verify(proveedor, never()).calcularRutaCiclista(any(), any());
    }

    @Test
    void busquedaDesde3CaracteresYHasta6Sugerencias() {
        assertThat(servicio.buscarLugares("ab")).isEmpty();
        assertThat(servicio.buscarLugares(null)).isEmpty();
        when(proveedor.buscarLugares("arequipa", 6)).thenReturn(
                java.util.stream.IntStream.range(0, 8).mapToObj(i -> new Lugar("L" + i, "Lince", -12.0, -77.0)).toList());
        assertThat(servicio.buscarLugares(" Arequipa ")).hasSize(6);
        verify(proveedor, never()).buscarLugares(anyString(), eq(0));
        when(proveedor.lugarEn(any())).thenReturn(new Lugar("Av. X", "Lince", -12.0, -77.0));
        assertThat(servicio.lugarEn(-12.0, -77.0).distrito()).isEqualTo("Lince");
        verify(proveedor).buscarLugares(anyString(), anyInt());
    }
}
