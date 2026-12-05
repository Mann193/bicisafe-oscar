package pe.edu.untels.bicisafe.commons.seguridad;

import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** Lectura de claves RSA en formato PEM (las claves se pasan por variables de entorno). */
public final class ClavesRsa {

    private ClavesRsa() {
    }

    public static RSAPublicKey leerPublica(String pem) {
        try {
            byte[] der = decodificar(pem, "PUBLIC KEY");
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        } catch (Exception e) {
            throw new IllegalStateException("La clave pública RSA no tiene un formato PEM válido", e);
        }
    }

    public static RSAPrivateKey leerPrivada(String pem) {
        try {
            byte[] der = decodificar(pem, "PRIVATE KEY");
            return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (Exception e) {
            throw new IllegalStateException("La clave privada RSA debe estar en PEM PKCS#8", e);
        }
    }

    public static String aPem(byte[] der, String tipo) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der);
        return "-----BEGIN " + tipo + "-----\n" + base64 + "\n-----END " + tipo + "-----\n";
    }

    private static byte[] decodificar(String pem, String tipo) {
        String limpio = pem
                .replace("\\n", "\n")
                .replace("-----BEGIN " + tipo + "-----", "")
                .replace("-----END " + tipo + "-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(limpio);
    }
}
