package eda.atencion.aplicacion;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Deriva una huella de la contraseña. La sal aleatoria se guarda junto a la huella. */
final class ClavesAcceso {
    private static final int ITERACIONES = 600_000;
    private static final int BYTES_SAL = 16;
    private static final int BITS_HUELLA = 256;
    private static final SecureRandom AZAR = new SecureRandom();

    private ClavesAcceso() {}

    static String generarSal() {
        byte[] sal = new byte[BYTES_SAL];
        AZAR.nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    static String generarHash(char[] contrasena, String sal) {
        return Base64.getEncoder().encodeToString(derivar(contrasena, sal));
    }

    static boolean coincide(char[] contrasena, String sal, String hash) {
        return MessageDigest.isEqual(derivar(contrasena, sal), Base64.getDecoder().decode(hash));
    }

    static void validarFormato(String sal, String hash) {
        if (Base64.getDecoder().decode(sal).length != BYTES_SAL
                || Base64.getDecoder().decode(hash).length != BITS_HUELLA / 8) {
            throw new IllegalArgumentException("La sal o el hash tienen una longitud inválida.");
        }
    }

    private static byte[] derivar(char[] contrasena, String sal) {
        byte[] bytesSal = Base64.getDecoder().decode(sal);
        PBEKeySpec parametros = new PBEKeySpec(contrasena, bytesSal, ITERACIONES, BITS_HUELLA);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(parametros).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("No se pudo comprobar la contraseña.", error);
        } finally {
            parametros.clearPassword();
        }
    }
}
