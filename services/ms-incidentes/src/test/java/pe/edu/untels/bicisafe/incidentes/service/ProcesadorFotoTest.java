package pe.edu.untels.bicisafe.incidentes.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;

/** La foto se guarda en JPEG de 1 MB como máximo (AD-12). */
class ProcesadorFotoTest {

    private final ProcesadorFoto procesador = new ProcesadorFoto();

    private static byte[] imagen(int lado, String formato, boolean ruido) throws Exception {
        BufferedImage img = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, lado, lado);
        g.dispose();
        if (ruido) {
            Random r = new Random(1);
            for (int x = 0; x < lado; x++) {
                for (int y = 0; y < lado; y++) {
                    img.setRGB(x, y, r.nextInt());
                }
            }
        }
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(img, formato, salida);
        return salida.toByteArray();
    }

    @Test
    void convierteUnaImagenGrandeEnJpegDeMenosDe1Mb() throws Exception {
        byte[] png = imagen(760, "png", true);
        assertThat(png.length).isBetween(ProcesadorFoto.TAMANO_MAXIMO, ProcesadorFoto.TAMANO_MAXIMO_ENTRADA);
        byte[] resultado = procesador.normalizar(png);
        assertThat(resultado.length).isLessThanOrEqualTo(ProcesadorFoto.TAMANO_MAXIMO);
        assertThat(resultado[0] & 0xFF).isEqualTo(0xFF);
        assertThat(resultado[1] & 0xFF).isEqualTo(0xD8);
        assertThat(ImageIO.read(new java.io.ByteArrayInputStream(resultado)).getWidth()).isLessThanOrEqualTo(1600);
    }

    @Test
    void rechazaFotosDeMasDe2MbOQueNoSonJpgNiPng() throws Exception {
        assertThatThrownBy(() -> procesador.normalizar(imagen(1200, "png", true)))
                .isInstanceOf(SolicitudInvalidaExcepcion.class).hasMessage("La foto debe ser JPG o PNG de hasta 2 MB.");
        assertThatThrownBy(() -> procesador.normalizar(imagen(100, "gif", false)))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
    }

    @Test
    void dejaIgualUnJpegPequeno() throws Exception {
        byte[] jpeg = imagen(200, "jpg", false);
        assertThat(procesador.normalizar(jpeg)).isSameAs(jpeg);
    }

    @Test
    void rechazaArchivosQueNoSonImagenes() {
        assertThatThrownBy(() -> procesador.normalizar("hola".getBytes())).isInstanceOf(SolicitudInvalidaExcepcion.class);
    }
}
