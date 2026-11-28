package com.example.parqueo_hospital.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

public final class HashContrasenas {
    private static final int ITERACIONES = 120_000;
    private static final int BITS_CLAVE = 256;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private HashContrasenas() { }

    public static String generarHash(char[] contrasena) {
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        byte[] derivado = derivar(contrasena, sal);
        return "pbkdf2$" + ITERACIONES + "$" + Base64.getEncoder().encodeToString(sal)
                + "$" + Base64.getEncoder().encodeToString(derivado);
    }

    public static boolean verificar(char[] contrasena, String codificado) {
        if (codificado == null) return false;
        if (codificado.startsWith("sha256$")) {
            try {
                byte[] esperado = HexFormat.of().parseHex(codificado.substring("sha256$".length()));
                byte[] real = java.security.MessageDigest.getInstance("SHA-256")
                        .digest(new String(contrasena).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                if (real.length != esperado.length) return false;
                int diferencia = 0;
                for (int i = 0; i < real.length; i++) diferencia |= real[i] ^ esperado[i];
                return diferencia == 0;
            } catch (IllegalArgumentException | GeneralSecurityException e) {
                return false;
            }
        }
        try {
            String[] partes = codificado.split("\\$", -1);
            if (partes.length != 4 || !partes[0].equals("pbkdf2")) return false;
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] real = derivar(contrasena, sal, iteraciones);
            if (real.length != esperado.length) return false;
            int diferencia = 0;
            for (int i = 0; i < real.length; i++) diferencia |= real[i] ^ esperado[i];
            return diferencia == 0;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivar(char[] contrasena, byte[] sal) {
        return derivar(contrasena, sal, ITERACIONES);
    }

    private static byte[] derivar(char[] contrasena, byte[] sal, int iteraciones) {
        PBEKeySpec especificacion = new PBEKeySpec(contrasena, sal, iteraciones, BITS_CLAVE);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("El entorno no admite PBKDF2WithHmacSHA256.", e);
        } finally {
            especificacion.clearPassword();
        }
    }
}
