package pe.edu.untels.bicisafe.commons.geo;

import java.util.ArrayList;
import java.util.List;

/**
 * Codifica y decodifica trazados con el algoritmo de polilínea codificada (precisión 1e-5).
 * ms-rutas envía así la geometría completa de la ruta a ms-incidentes en una sola llamada
 * GET /cercanos sin superar el tamaño máximo de una URL.
 */
public final class Polilinea {

    private Polilinea() {
    }

    /** @param puntos lista de pares [latitud, longitud] */
    public static String codificar(List<double[]> puntos) {
        StringBuilder resultado = new StringBuilder();
        long latAnterior = 0;
        long lngAnterior = 0;
        for (double[] punto : puntos) {
            long lat = Math.round(punto[0] * 1e5);
            long lng = Math.round(punto[1] * 1e5);
            codificarValor(lat - latAnterior, resultado);
            codificarValor(lng - lngAnterior, resultado);
            latAnterior = lat;
            lngAnterior = lng;
        }
        return resultado.toString();
    }

    /** @return lista de pares [latitud, longitud] */
    public static List<double[]> decodificar(String texto) {
        List<double[]> puntos = new ArrayList<>();
        int indice = 0;
        long lat = 0;
        long lng = 0;
        while (indice < texto.length()) {
            long[] dLat = decodificarValor(texto, indice);
            indice = (int) dLat[1];
            long[] dLng = decodificarValor(texto, indice);
            indice = (int) dLng[1];
            lat += dLat[0];
            lng += dLng[0];
            puntos.add(new double[] {lat / 1e5, lng / 1e5});
        }
        return puntos;
    }

    /** Reduce el número de puntos conservando el primero y el último. */
    public static List<double[]> simplificar(List<double[]> puntos, int maximo) {
        if (puntos.size() <= maximo || maximo < 2) {
            return puntos;
        }
        List<double[]> resultado = new ArrayList<>(maximo);
        double paso = (puntos.size() - 1) / (double) (maximo - 1);
        for (int i = 0; i < maximo; i++) {
            resultado.add(puntos.get((int) Math.round(i * paso)));
        }
        return resultado;
    }

    private static void codificarValor(long valor, StringBuilder destino) {
        long v = valor < 0 ? ~(valor << 1) : valor << 1;
        while (v >= 0x20) {
            destino.append((char) ((0x20 | (v & 0x1f)) + 63));
            v >>= 5;
        }
        destino.append((char) (v + 63));
    }

    private static long[] decodificarValor(String texto, int inicio) {
        long resultado = 0;
        int desplazamiento = 0;
        int indice = inicio;
        int b;
        do {
            if (indice >= texto.length()) {
                throw new IllegalArgumentException("Polilínea mal formada");
            }
            b = texto.charAt(indice++) - 63;
            resultado |= (long) (b & 0x1f) << desplazamiento;
            desplazamiento += 5;
        } while (b >= 0x20);
        long valor = (resultado & 1) != 0 ? ~(resultado >> 1) : resultado >> 1;
        return new long[] {valor, indice};
    }
}
