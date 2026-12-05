package pe.edu.untels.bicisafe.incidentes.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.springframework.stereotype.Component;
import pe.edu.untels.bicisafe.commons.error.SolicitudInvalidaExcepcion;

/**
 * Deja la foto en JPEG de 1 MB como máximo antes de subirla (AD-12). La SPA ya la comprime;
 * esta es la segunda barrera por si llega una imagen más grande.
 */
@Component
public class ProcesadorFoto {

    static final int TAMANO_MAXIMO = 1024 * 1024;
    /** HU-11: se aceptan fotos JPG o PNG de hasta 2 MB. */
    static final int TAMANO_MAXIMO_ENTRADA = 2 * 1024 * 1024;
    private static final String MENSAJE_FORMATO = "La foto debe ser JPG o PNG de hasta 2 MB.";
    private static final int LADO_MAXIMO = 1600;

    public byte[] normalizar(byte[] original) {
        if (original.length > TAMANO_MAXIMO_ENTRADA || !(esJpeg(original) || esPng(original))) {
            throw new SolicitudInvalidaExcepcion("foto", MENSAJE_FORMATO);
        }
        BufferedImage imagen = leer(original);
        if (original.length <= TAMANO_MAXIMO && esJpeg(original)) {
            return original;
        }
        BufferedImage reducida = reducir(imagen, LADO_MAXIMO);
        float calidad = 0.85f;
        byte[] resultado = aJpeg(reducida, calidad);
        while (resultado.length > TAMANO_MAXIMO && calidad > 0.3f) {
            calidad -= 0.15f;
            resultado = aJpeg(reducida, calidad);
        }
        if (resultado.length > TAMANO_MAXIMO) {
            resultado = aJpeg(reducir(reducida, LADO_MAXIMO / 2), 0.6f);
        }
        return resultado;
    }

    private static BufferedImage leer(byte[] datos) {
        try {
            BufferedImage imagen = ImageIO.read(new ByteArrayInputStream(datos));
            if (imagen == null) {
                throw new SolicitudInvalidaExcepcion("foto", "La foto debe ser una imagen JPEG o PNG.");
            }
            return imagen;
        } catch (IOException e) {
            throw new SolicitudInvalidaExcepcion("foto", "No se pudo leer la foto.");
        }
    }

    private static boolean esPng(byte[] datos) {
        return datos.length > 8 && (datos[0] & 0xFF) == 0x89 && datos[1] == 'P' && datos[2] == 'N' && datos[3] == 'G';
    }

    private static boolean esJpeg(byte[] datos) {
        return datos.length > 3 && (datos[0] & 0xFF) == 0xFF && (datos[1] & 0xFF) == 0xD8;
    }

    private static BufferedImage reducir(BufferedImage imagen, int ladoMaximo) {
        int ancho = imagen.getWidth();
        int alto = imagen.getHeight();
        double escala = Math.min(1.0, ladoMaximo / (double) Math.max(ancho, alto));
        int nuevoAncho = Math.max(1, (int) Math.round(ancho * escala));
        int nuevoAlto = Math.max(1, (int) Math.round(alto * escala));
        BufferedImage destino = new BufferedImage(nuevoAncho, nuevoAlto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = destino.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(imagen, 0, 0, nuevoAncho, nuevoAlto, java.awt.Color.WHITE, null);
        g.dispose();
        return destino;
    }

    private static byte[] aJpeg(BufferedImage imagen, float calidad) {
        Iterator<ImageWriter> escritores = ImageIO.getImageWritersByFormatName("jpeg");
        ImageWriter escritor = escritores.next();
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (ImageOutputStream flujo = ImageIO.createImageOutputStream(salida)) {
            escritor.setOutput(flujo);
            ImageWriteParam parametros = escritor.getDefaultWriteParam();
            parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parametros.setCompressionQuality(calidad);
            escritor.write(null, new IIOImage(imagen, null, null), parametros);
        } catch (IOException e) {
            throw new SolicitudInvalidaExcepcion("foto", "No se pudo procesar la foto.");
        } finally {
            escritor.dispose();
        }
        return salida.toByteArray();
    }
}
