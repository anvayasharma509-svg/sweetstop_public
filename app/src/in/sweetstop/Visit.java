package in.sweetstop;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One visit to a cart. Suggestions are only labelled by a heading above them, so once that has scrolled off,
 * what was seen before tells suggestions from the items in the cart.
 */
final class Visit {
    private final Set<String> items = new HashSet<>(), suggestions = new HashSet<>();
    private boolean headingSeen, sweetSuggested, added, blinkit, startSeen, endSeen, itemsSeen, itemShowing, lastSuggested, unseen;
    private String unsure;
    private int checkedTotal = -1, passTotal = -1;
    /** The bill when this app's cart was last found free of sweets. Kept after leaving the cart. */
    private int cleanTotal = -1;
    private String app = "";

    void open(String pkg) {
        if (pkg.equals(app)) return;
        reset();
        app = pkg;
        cleanTotal = -1;
    }

    void reset() {
        items.clear();
        suggestions.clear();
        headingSeen = sweetSuggested = added = blinkit = startSeen = endSeen = itemsSeen = itemShowing = lastSuggested = unseen = false;
        passTotal = -1;
        unsure = null;
        checkedTotal = -1;
    }

    boolean blinkit(boolean now) { return blinkit |= now; }

    /** Notes which parts of a cart are showing, before result(). */
    void saw(boolean start, boolean item, boolean end, boolean cards, int total) {
        // A changed bill means the items may have changed, so the list has to be looked through again.
        if (total >= 0 && total != passTotal) { startSeen = endSeen = false; passTotal = total; }
        startSeen |= start;
        endSeen |= end;
        itemShowing = item;
        itemsSeen |= item;
        // Opened part way down, so nothing is known about the items above.
        unseen = blinkit && cards && !itemsSeen;
    }

    /** Whether a screen with no heading on it shows suggestions. */
    boolean onlySuggestions(List<String> lines) {
        if (!headingSeen) return false;
        int a = 0, b = 0;
        for (String l : lines) {
            boolean item = items.contains(l), suggested = suggestions.contains(l);
            if (item && !suggested) a++;
            if (suggested && !item) b++;
        }
        // The list is read from the top, so something new after the heading is further down.
        return a == 0 || b > a;
    }

    /**
     * @param heading whether the row that ends the items is showing
     * @param sweet a sweet among the items, or null
     * @return the sweet to block for, or null
     */
    String result(boolean heading, List<String> above, List<String> below, String sweet, boolean suggestedSweet, int total) {
        items.addAll(above);
        suggestions.addAll(below);
        headingSeen |= heading;
        sweetSuggested |= suggestedSweet;
        cleared = false;
        if (sweet != null) {
            added = false;
            unsure = heading ? null : SweetMatcher.normalise(sweet);
            return sweet;
        }
        // A suggestion blamed earlier, now known to be one.
        if (unsure != null && below.contains(unsure)) { unsure = null; cleared = !added; }
        // Swiggy adds items just above the heading. Blinkit may not, so there the whole list has to go past.
        if (blinkit ? startSeen && endSeen : heading && !above.isEmpty()) {
            startSeen = endSeen = false;
            if (total >= 0) checkedTotal = cleanTotal = total;
            cleared |= added;
            added = false;
        } else if (!added) {
            if (unseen && (total < 0 || total != cleanTotal)) ask();
            else if (checkedTotal < 0) checkedTotal = total;
            else if (rose(total)) {
                // The bill went up: a suggested sweet may have just been added, unless it was plainly another item.
                if (itemShowing ? suggestedSweet || lastSuggested : sweetSuggested) ask();
                else if (itemShowing) checkedTotal = total;
            }
        }
        lastSuggested = suggestedSweet;
        return added ? Screen.CHECK : null;
    }

    private void ask() { added = true; startSeen = endSeen = false; }

    /** A picture can show the rupee sign as an extra digit, so 7207 and 207 count as the same bill. */
    private boolean rose(int total) {
        String now = "" + total, was = "" + checkedTotal;
        if (total < 0 || now.equals(was)) return false;
        if (Math.abs(now.length() - was.length()) == 1 && (now.endsWith(was) || was.endsWith(now))) return false;
        return total > checkedTotal || was.length() > 3 && total > Integer.parseInt(was.substring(1));
    }

    /** Set by result(): the last block turned out to be for a suggestion. */
    boolean cleared;
}
