package pe.edu.untels.bicisafe.incidentes.integracion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.commons.geo.Polilinea;
import pe.edu.untels.bicisafe.incidentes.domain.EstadoIncidente;
import pe.edu.untels.bicisafe.incidentes.domain.Incidente;
import pe.edu.untels.bicisafe.incidentes.repository.CategoriaRepository;
import pe.edu.untels.bicisafe.incidentes.repository.IncidenteRepository;
import pe.edu.untels.bicisafe.incidentes.service.IncidenteService;

/**
 * Integración con PostgreSQL + PostGIS real (migraciones Flyway, índices GiST y consultas
 * ST_DWithin). Corre en GitHub Actions con un contenedor postgis y localmente si existe
 * la variable BICISAFE_PRUEBAS_BD=true.
 */
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "BICISAFE_PRUEBAS_BD", matches = "true")
@TestPropertySource(properties = {
        "bicisafe.jwt.clave-publica=",
        "bicisafe.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.task.scheduling.enabled=false"
})
class PostgisIntegracionTest {

    @Autowired
    private IncidenteRepository incidentes;
    @Autowired
    private CategoriaRepository categorias;
    @Autowired
    private IncidenteService servicio;

    @Test
    void encuentraIncidentesA150MetrosDelTrazadoYDetectaDuplicados() {
        // Zona de prueba en Lurín, lejos de otros datos de desarrollo; la transacción se revierte al final.
        var bache = categorias.findByCodigoIgnoreCase("BACHE").orElseThrow();
        Instant ahora = Instant.now();
        Incidente cerca = incidentes.save(Incidente.reportar(bache, "Cerca", "d", "u", "Lince", -12.2700, -76.8702,
                UUID.randomUUID(), ahora));
        incidentes.save(Incidente.reportar(bache, "Lejos", "d", "u", "Lince", -12.2700, -76.8850, UUID.randomUUID(), ahora));
        incidentes.flush();

        String trazado = Polilinea.codificar(List.of(new double[] {-12.26, -76.870}, new double[] {-12.28, -76.870}));
        var resultado = servicio.cercanosATrazado(trazado, 150.0);

        assertThat(resultado).extracting("id").containsExactly(cerca.getId());
        Instant hace24h = ahora.minusSeconds(24 * 3600);
        assertThat(incidentes.existeDuplicado(bache.getId(), -12.2702, -76.8702, 50, ahora, hace24h)).isTrue();
        assertThat(incidentes.existeDuplicado(bache.getId(), -12.2750, -76.8702, 50, ahora, hace24h)).isFalse();
        // Un reporte vencido hace poco sigue contando como duplicado dentro de las 24 horas (HU-11).
        Incidente vencido = Incidente.reportar(bache, "Viejo", "d", "u", null, -12.2900, -76.8702, UUID.randomUUID(),
                ahora.minusSeconds(3 * 3600));
        vencido.expirarSiVencio(ahora);
        incidentes.saveAndFlush(vencido);
        assertThat(incidentes.existeDuplicado(bache.getId(), -12.2901, -76.8702, 50, ahora, hace24h)).isTrue();
        assertThat(incidentes.existeDuplicado(bache.getId(), -12.2901, -76.8702, 50, ahora, ahora.minusSeconds(3600))).isFalse();
    }

    @Test
    void lasEstadisticasAgrupanPorDistritoCategoriaYEstado() {
        var bache = categorias.findByCodigoIgnoreCase("BACHE").orElseThrow();
        incidentes.save(Incidente.reportar(bache, "a", "d", "u", "Surco", -12.13, -76.99, UUID.randomUUID(), Instant.now()));
        incidentes.flush();
        Instant desde = Instant.now().minusSeconds(3600);
        Instant hasta = Instant.now().plusSeconds(3600);
        assertThat(incidentes.contarPorDistrito(desde, hasta)).extracting("clave").contains("Surco");
        assertThat(incidentes.contarPorEstado(desde, hasta)).extracting("clave").contains(EstadoIncidente.PENDIENTE.name());
        assertThat(incidentes.contarPorCategoria(desde, hasta)).extracting("clave").contains("Bache");
    }
}
