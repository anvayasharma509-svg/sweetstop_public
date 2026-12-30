package in.sweetstop;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class Store {
    static final long APPROVAL_MS = 15 * 60_000L;
    private static final long LOCKOUT_MS = 10 * 60_000L;
    private final SharedPreferences p;

    Store(Context c) { p = c.getSharedPreferences("sweetstop", Context.MODE_PRIVATE); }

    String get(String key) { return p.getString(key, ""); }
    void set(String key, String v) { p.edit().putString(key, v.trim()).apply(); }

    /** Practice mode blocks but sends no messages. Locked mode messages people and needs a code to change. */
    boolean locked() { return p.getBoolean("locked", false); }

    List<String> lockWithNewCodes() {
        List<String> codes = Codes.generate(20);
        String salt = UUID.randomUUID().toString();
        Set<String> hashes = new HashSet<>();
        for (String c : codes) hashes.add(Codes.hash(salt, c));
        p.edit().putString("salt", salt).putStringSet("codes", hashes).putBoolean("locked", true)
                .putInt("wrong", 0).putLong("approvedUntil", 0).commit();
        return codes;
    }

    void unlock() { p.edit().putBoolean("locked", false).commit(); }

    int codesLeft() { return p.getStringSet("codes", new HashSet<>()).size(); }

    boolean lockedOut() { return System.currentTimeMillis() < p.getLong("lockoutUntil", 0); }

    /** Uses up the code if it is right. */
    boolean redeem(String code) {
        if (lockedOut()) return false;
        Set<String> left = new HashSet<>(p.getStringSet("codes", new HashSet<>()));
        if (left.remove(Codes.hash(get("salt"), code))) {
            p.edit().putStringSet("codes", left).putInt("wrong", 0).commit();
            return true;
        }
        int wrong = p.getInt("wrong", 0) + 1;
        SharedPreferences.Editor e = p.edit().putInt("wrong", wrong % 5);
        if (wrong >= 5) e.putLong("lockoutUntil", System.currentTimeMillis() + LOCKOUT_MS);
        e.commit();
        return false;
    }

    void approve() { p.edit().putLong("approvedUntil", System.currentTimeMillis() + APPROVAL_MS).commit(); }
    boolean approved() { return System.currentTimeMillis() < p.getLong("approvedUntil", 0); }

    long lastAlert() { return p.getLong("lastAlert", 0); }
    void alertedNow() { p.edit().putLong("lastAlert", System.currentTimeMillis()).apply(); }

    SweetMatcher matcher() { return new SweetMatcher(words("allow"), words("block")); }

    private List<String> words(String key) {
        List<String> out = new ArrayList<>();
        for (String s : get(key).split("[,\\n]")) if (!s.trim().isEmpty()) out.add(s.trim());
        return out;
    }
}
