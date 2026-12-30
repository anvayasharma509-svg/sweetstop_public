package in.sweetstop;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Checks one-time codes made by version 0.4. New ones are no longer made: approval is by text reply. */
public final class Codes {
    private Codes() {}

    public static String hash(String salt, String code) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest((salt + ":" + code.trim()).getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x));
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
