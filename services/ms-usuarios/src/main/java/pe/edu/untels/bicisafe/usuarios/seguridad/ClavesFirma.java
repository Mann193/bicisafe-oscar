package pe.edu.untels.bicisafe.usuarios.seguridad;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pe.edu.untels.bicisafe.commons.seguridad.ClavesRsa;

/**
 * Par de claves RSA con el que ms-usuarios firma los JWT (RS256, AD-05). En producción
 * las claves llegan por variables de entorno; si faltan (desarrollo local) se genera un
 * par temporal y los demás servicios leen la clave pública desde /api/v1/auth/jwks.
 */
@Component
public class ClavesFirma {

    private static final Logger LOGGER = LoggerFactory.getLogger(ClavesFirma.class);

    private final RSAPublicKey publica;
    private final RSAPrivateKey privada;
    private final String idClave;

    public ClavesFirma(@Value("${bicisafe.jwt.clave-privada:}") String privadaPem,
                       @Value("${bicisafe.jwt.clave-publica:}") String publicaPem,
                       @Value("${bicisafe.jwt.id-clave:bicisafe-1}") String idClave) {
        this.idClave = idClave;
        if (!privadaPem.isBlank() && !publicaPem.isBlank()) {
            this.privada = ClavesRsa.leerPrivada(privadaPem);
            this.publica = ClavesRsa.leerPublica(publicaPem);
        } else {
            LOGGER.warn("Sin claves RSA configuradas: se genera un par temporal (solo para desarrollo).");
            KeyPair par = generar();
            this.privada = (RSAPrivateKey) par.getPrivate();
            this.publica = (RSAPublicKey) par.getPublic();
        }
    }

    private static KeyPair generar() {
        try {
            KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
            generador.initialize(2048);
            return generador.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public RSAKey claveCompleta() {
        return new RSAKey.Builder(publica).privateKey(privada).keyID(idClave).build();
    }

    public RSAPublicKey publica() {
        return publica;
    }

    /** Conjunto JWKS con solo la clave pública (lo que se publica). */
    public Map<String, Object> jwksPublico() {
        return new JWKSet(new RSAKey.Builder(publica).keyID(idClave).build()).toJSONObject();
    }

    public String idClave() {
        return idClave;
    }
}
