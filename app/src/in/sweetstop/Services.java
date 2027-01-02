package in.sweetstop;

/** Edits Android's list of accessibility services without disturbing anyone else's. */
public final class Services {
    private Services() {}

    public static String change(String list, String me, boolean on) {
        StringBuilder out = new StringBuilder();
        for (String s : (list == null ? "" : list).split(":")) {
            if (s.isEmpty() || s.equals("null") || same(s, me)) continue;
            out.append(out.length() == 0 ? "" : ":").append(s);
        }
        if (on) out.append(out.length() == 0 ? "" : ":").append(me);
        return out.toString();
    }

    /** "pkg/.Name" and "pkg/pkg.Name" are the same service. */
    static boolean same(String a, String b) { return full(a).equals(full(b)); }

    private static String full(String s) {
        int i = s.indexOf('/');
        return i > 0 && s.startsWith(".", i + 1) ? s.substring(0, i + 1) + s.substring(0, i) + s.substring(i + 1) : s;
    }
}
