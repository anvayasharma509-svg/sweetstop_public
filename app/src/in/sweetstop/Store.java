package in.sweetstop;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Store {
    static final long APPROVAL_MS = 15 * 60_000L;
    private static final long ASK_AGAIN_MS = 15 * 60_000L, REFUSED_MS = 60 * 60_000L;
    private static final long LOCKOUT_MS = 10 * 60_000L;
    private final SharedPreferences p;

    Store(Context c) { p = c.getSharedPreferences("sweetstop", Context.MODE_PRIVATE); }

    String get(String key) { return p.getString(key, ""); }
    void set(String key, String v) { p.edit().putString(key, v.trim()).apply(); }

    /** Practice mode blocks but sends no messages. Locked mode messages people and needs their reply to change. */
    boolean locked() { return p.getBoolean("locked", false); }

    void lock() {
        p.edit().putBoolean("locked", true).remove("codes").remove("salt").putLong("approvedUntil", 0)
                .putString("ask", Replies.Ask.NONE.name()).putLong("askAgainAt", 0).commit();
    }

    /** "phone1" or "phone2" if the number is one of the two contacts. */
    String contact(String number) {
        for (String k : new String[] {"phone1", "phone2"}) if (Replies.samePhone(get(k), number)) return k;
        return null;
    }

    /** Whether this contact's current number has replied by SMS before. */
    boolean replies(String key) { return Replies.samePhone(get(key), get("works_" + key)); }

    Replies.Ask asking() {
        Replies.Ask a = Replies.Ask.valueOf(p.getString("ask", Replies.Ask.NONE.name()));
        return Replies.open(a, p.getLong("askedAt", 0), System.currentTimeMillis()) ? a : Replies.Ask.NONE;
    }

    /** Minutes to wait before asking again, so nobody gets pestered. 0 means ask away. */
    int waitMinutes() {
        long left = p.getLong("askAgainAt", 0) - System.currentTimeMillis();
        return left <= 0 ? 0 : (int) Math.min(60, left / 60_000 + 1);
    }

    void asked(Replies.Ask a) {
        long now = System.currentTimeMillis();
        p.edit().putString("ask", a.name()).putLong("askedAt", now)
                .putLong("askAgainAt", a == Replies.Ask.TEST ? 0 : now + ASK_AGAIN_MS).commit();
    }

    void askAgainNow() { p.edit().putLong("askAgainAt", 0).commit(); }

    /** Applies a reply. Each request is answered once; the same text arriving twice does nothing. */
    Replies.Answer answer(String key, String body) {
        synchronized (Store.class) {
            Replies.Ask ask = Replies.Ask.valueOf(p.getString("ask", Replies.Ask.NONE.name()));
            long now = System.currentTimeMillis();
            Replies.Answer a = Replies.read(ask, p.getLong("askedAt", 0), now, body);
            if (a == Replies.Answer.IGNORE) return a;
            // Replies are proven to work, so the old codes are no longer needed.
            SharedPreferences.Editor e = p.edit().putString("works_" + key, get(key)).remove("codes").remove("salt");
            if (a != Replies.Answer.WORKS) e.putString("ask", Replies.Ask.NONE.name()).putLong("askAgainAt", 0);
            if (a == Replies.Answer.ALLOW_SWEETS) e.putLong("approvedUntil", now + APPROVAL_MS);
            if (a == Replies.Answer.OPEN_SETTINGS) e.putBoolean("locked", false);
            if (a == Replies.Answer.REFUSED) e.putLong("askAgainAt", now + REFUSED_MS);
            e.commit();
            return a;
        }
    }

    void unlock() { p.edit().putBoolean("locked", false).commit(); }

    void listen(SharedPreferences.OnSharedPreferenceChangeListener l) { p.registerOnSharedPreferenceChangeListener(l); }
    void unlisten(SharedPreferences.OnSharedPreferenceChangeListener l) { p.unregisterOnSharedPreferenceChangeListener(l); }

    /** Codes from version 0.4. They work until the first text reply arrives. */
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

    boolean approved() { return System.currentTimeMillis() < p.getLong("approvedUntil", 0); }

    /** Remembers that automatic mode was working, so losing it is reported once. */
    void watching() { if (!p.getBoolean("watching", false)) p.edit().putBoolean("watching", true).commit(); }
    boolean takeWatching() {
        boolean was = p.getBoolean("watching", false);
        if (was) p.edit().putBoolean("watching", false).commit();
        return was;
    }

    long lastAlert() { return p.getLong("lastAlert", 0); }
    void alertedNow() { p.edit().putLong("lastAlert", System.currentTimeMillis()).apply(); }

    SweetMatcher matcher() { return new SweetMatcher(words("allow"), words("block")); }

    private List<String> words(String key) {
        List<String> out = new ArrayList<>();
        for (String s : get(key).split("[,\\n]")) if (!s.trim().isEmpty()) out.add(s.trim());
        return out;
    }
}
