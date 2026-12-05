package pe.edu.untels.bicisafe.rutas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HumoTest {
    @Test
    void compila() {
        assertThat(MsRutasApplication.class).isNotNull();
    }
}
