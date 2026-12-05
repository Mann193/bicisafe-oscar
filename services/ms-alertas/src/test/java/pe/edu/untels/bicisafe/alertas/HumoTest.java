package pe.edu.untels.bicisafe.alertas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HumoTest {
    @Test
    void compila() {
        assertThat(MsAlertasApplication.class).isNotNull();
    }
}
