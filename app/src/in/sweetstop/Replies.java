package in.sweetstop;

import java.util.Locale;

/** Decides what a text message from one of the two contacts means. */
public final class Replies {
    /** What was asked for. TEST only checks that replies arrive. */
    public enum Ask { NONE, TEST, SWEET, SETTINGS }
    public enum Answer { IGNORE, WORKS, ALLOW_SWEETS, OPEN_SETTINGS, REFUSED }

    /** A reply only counts for this long, so a late YES can't unlock a different evening. */
    public static final long OPEN_MS = 60 * 60_000L;

    private Replies() {}

    /** Compares the last 10 digits, so +91 98765 43210, 098765 43210 and 9876543210 all match. */
    public static boolean samePhone(String a, String b) {
        String x = digits(a), y = digits(b);
        return x.length() == 10 && x.equals(y);
    }

    static String digits(String s) {
        String d = s == null ? "" : s.replaceAll("[^0-9]", "");
        return d.length() < 10 ? "" : d.substring(d.length() - 10);
    }

    public static boolean open(Ask ask, long askedAt, long now) {
        return ask != Ask.NONE && now >= askedAt && now - askedAt < OPEN_MS;
    }

    public static Answer read(Ask ask, long askedAt, long now, String body) {
        if (!open(ask, askedAt, now) || body == null) return Answer.IGNORE;
        String[] words = body.toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", " ").trim().split(" ");
        String first = words[0];
        boolean yes = first.equals("yes"), no = first.equals("no"), unlock = first.equals("unlock");
        if (ask == Ask.TEST) return yes ? Answer.WORKS : Answer.IGNORE;
        if (no) return Answer.REFUSED;
        // Settings need their own word, so a YES meant for one sweet can't switch everything off.
        if (ask == Ask.SWEET && yes) return Answer.ALLOW_SWEETS;
        if (ask == Ask.SETTINGS && unlock) return Answer.OPEN_SETTINGS;
        return Answer.IGNORE;
    }
}
