package com.smartphonemod.data;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Hash bersalt untuk kunci layar dan sandi akun MySmapho (SHA-256 berulang). */
public final class LockUtil {
    private LockUtil() {}

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    public static String newSalt() {
        byte[] b = new byte[8];
        new SecureRandom().nextBytes(b);
        return hex(b);
    }

    public static String hash(String secret, String salt, int iterations) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = (salt + ":" + secret).getBytes(StandardCharsets.UTF_8);
            for (int i = 0; i < iterations; i++) d = md.digest(d);
            return hex(d);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean checkLock(PhoneSettings s, String secret) {
        return !s.lockHash.isEmpty() && hash(secret, s.lockSalt, 1000).equals(s.lockHash);
    }

    public static void setLock(PhoneSettings s, String type, String secret) {
        if (type.equals("swipe") || secret == null || secret.isEmpty()) {
            s.lockType = "swipe";
            s.lockSalt = "";
            s.lockHash = "";
            return;
        }
        s.lockType = type;
        s.lockSalt = newSalt();
        s.lockHash = hash(secret, s.lockSalt, 1000);
    }
}
