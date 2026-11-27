package org.delcom.ifs25035springbootcashflow.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class PasswordHasher {

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        return digest("SHA-256", rawPassword);
    }

    public static boolean verify(String rawPassword, String hash) {
        return hash(rawPassword).equals(hash);
    }

    static String digest(String algorithm, String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance(algorithm);
            return HexFormat.of().formatHex(md.digest(rawPassword.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritma tidak tersedia: " + algorithm, e);
        }
    }
}