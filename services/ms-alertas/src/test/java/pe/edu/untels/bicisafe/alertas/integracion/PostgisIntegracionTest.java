package pe.edu.untels.bicisafe.alertas.integracion;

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
import pe.edu.untels.bicisafe.alertas.domain.RutaGuardada;
import pe.edu.untels.bicisafe.alertas.repository.RutaGuardadaRepository;

/** ST_DWithin real: rutas guardadas a 500 m o menos de un incidente (HU-17). */
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "BICISAFE_PRUEBAS_BD", matches = "true")
@TestPropertySource(properties = {"bicisafe.jwt.clave-publica=", "bicisafe.jwt.jwk-set-uri=http://localhost:1/jwks"})
class PostgisIntegracionTest {

    @Autowired
    private RutaGuardadaRepository rutas;

    @Test
    void encuentraSoloLasRutasA500MetrosConAlertasActivas() {
        // Zona de prueba en Lurín; la transacción se revierte al final.
        UUID usuario = UUID.randomUUID();
        RutaGuardada cerca = rutas.save(RutaGuardada.nueva(usuario, "Cerca", "a", "b", 2, 8,
                List.of(new double[] {-12.26, -76.870}, new double[] {-12.28, -76.870}), Instant.now()));
        RutaGuardada lejos = rutas.save(RutaGuardada.nueva(usuario, "Lejos", "a", "b", 2, 8,
                List.of(new double[] {-12.26, -76.900}, new double[] {-12.28, -76.900}), Instant.now()));
        RutaGuardada apagada = RutaGuardada.nueva(usuario, "Sin alertas", "a", "b", 2, 8,
                List.of(new double[] {-12.26, -76.871}, new double[] {-12.28, -76.871}), Instant.now());
        apagada.cambiarAlertas(false);
        rutas.save(apagada);
        rutas.flush();

        var afectadas = rutas.buscarAfectadas(-12.27, -76.8735, 500);

        assertThat(afectadas).extracting(RutaGuardada::getId).contains(cerca.getId())
                .doesNotContain(lejos.getId(), apagada.getId());
        assertThat(rutas.eliminarDeUsuario(usuario)).isEqualTo(3);
    }
}
