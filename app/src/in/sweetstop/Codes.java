package in.sweetstop;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** One-time codes. Only salted hashes are kept, so the phone cannot show them again. */
public final class Codes {
    private Codes() {}

    public static List<String> generate(int n) {
        SecureRandom r = new SecureRandom();
        Set<String> out = new LinkedHashSet<>();
        while (out.size() < n) out.add(String.format(java.util.Locale.ROOT, "%06d", r.nextInt(1000000)));
        return new ArrayList<>(out);
    }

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
