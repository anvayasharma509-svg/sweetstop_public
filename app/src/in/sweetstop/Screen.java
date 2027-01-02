package in.sweetstop;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What one screen of a delivery app shows, worked out from its text in reading order. */
public final class Screen {
    public final boolean blank;
    /** A cart: shows a bill or a pay button. */
    public final boolean cart;
    /** A page for choosing how to pay. */
    public final boolean payment;
    /** Name of the first sweet in the cart, or null. */
    public final String sweet;
    /** An earlier block was for a suggestion, not for something in the cart. */
    public final boolean cleared;

    /** Stands in for a sweet's name when the items need to be seen first. */
    public static final String CHECK = "items not checked";

    private static final String[] CART = {
        "to pay", "bill details", "bill summary", "place order", "proceed to pay", "grand total",
        "pay using", "slide to pay", "click to pay", "total bill", "item total", "items total",
        "proceed to checkout", "bill total", "apply coupon", "savings corner", "cooking requests",
    };
    /** Button text such as "Pay ₹100", alone or inside a longer label. */
    private static final Pattern PAY_AMOUNT = Pattern.compile("(^| )pay (rs |inr )?\\d");
    private static final Pattern VEG_SYMBOL = Pattern.compile("^[O0]\\p{Lu}\\p{Ll}");
    private static final String[] PAYMENT = {
        "payment options", "select payment method", "payment methods", "choose payment method",
        "preferred payment", "add new upi id", "pay by any upi app",
    };
    /** Past or running orders also show a bill, but nothing can be bought there. */
    private static final String[] PAST_ORDER = {
        "order id", "order delivered", "order details", "order summary", "reorder", "repeat order",
        "download invoice", "order placed", "order confirmed", "track order", "rate order",
    };
    /** Under these headings the app is advertising, not listing the cart. */
    private static final String[] SUGGESTIONS = {
        "you may also like", "you might also like", "complete your meal", "before you checkout",
        "frequently bought", "did you forget", "people also bought", "customers also bought",
        "recommended for you", "similar products", "last minute", "missed something",
        "add more to", "goes well with", "top picks", "your wishlist",
    };
    private static final String[] AFTER_SUGGESTIONS = {
        "bill details", "bill summary", "to pay", "item total", "items total", "delivery in",
        "your items", "items in cart", "review your order",
    };

    /** Blinkit: a row that starts a group of items. Deals can come before the first one. */
    private static final String[] ITEMS_START = {"delivery in", "shipment of"};
    private static final String[] DEALS = {"special deals"};
    private static final String WISHLIST = "move to wishlist";
    private static final Pattern QUANTITY = Pattern.compile("\\d{1,2}");

    private Screen(boolean blank, boolean cart, boolean payment, String sweet, boolean cleared) {
        this.blank = blank; this.cart = cart; this.payment = payment; this.sweet = sweet; this.cleared = cleared;
    }

    /** In a picture of a cart, the item list ends at this row and suggestions follow. */
    private static final String[] END_OF_ITEMS = {"add items", "add more items", "cooking requests", "tap here if you need cutlery"};
    /** Tabs over the suggestions in a picture. */
    private static final String[] TABS = {"popular", "beverages", "side", "sides", "desserts"};
    /** In a picture these come after the suggestions. */
    private static final String[] BELOW = {
        "savings corner", "apply coupon", "bill details", "bill summary", "item total", "delivery instructions",
    };
    private static final Pattern TOTAL = Pattern.compile("(?:^| )(?:pay|to pay|grand total|bill total|total bill) (?:rs |inr |[a-z] ?)?(\\d+)");

    public static Screen read(List<String> texts, SweetMatcher matcher) { return read(texts, matcher, false, new Visit()); }
    static Screen read(List<String> texts, SweetMatcher matcher, Visit visit) { return read(texts, matcher, false, visit); }

    /** For lines recognised in a picture of a page already known to be a cart. */
    public static Screen readPicture(List<String> lines, SweetMatcher matcher) { return read(lines, matcher, true, new Visit()); }
    static Screen readPicture(List<String> lines, SweetMatcher matcher, Visit visit) { return read(lines, matcher, true, visit); }

    private static Screen read(List<String> texts, SweetMatcher matcher, boolean picture, Visit visit) {
        boolean cart = false, payment = false, past = false, heading = false, tabs = false, under = false, start = false, item = false, blinkit = false;
        int total = -1;
        List<String> all = new ArrayList<>(), norm = new ArrayList<>();
        for (String raw : texts) {
            String t = SweetMatcher.normalise(raw);
            norm.add(t);
            blinkit |= !picture && (t.contains(" is available for ") || t.equals(WISHLIST) || t.startsWith("shipment of "));
            if (t.length() > 60) continue;
            start |= !picture && starts(t, ITEMS_START);
            item |= !picture && t.equals(WISHLIST);
            // Blinkit's button reads as "₹150", then "TOTAL".
            if (!picture && t.equals("total") && norm.size() > 1 && norm.get(norm.size() - 2).matches("\\d{1,6}"))
                total = Integer.parseInt(norm.get(norm.size() - 2));
            // Some apps merge a whole row into one label, so these can sit mid-text.
            cart |= starts(t, CART) || (" " + t + " ").contains(" pay using ") || PAY_AMOUNT.matcher(t).find();
            payment |= starts(t, PAYMENT);
            past |= starts(t, PAST_ORDER);
            heading |= starts(t, SUGGESTIONS) || picture && starts(t, END_OF_ITEMS);
            tabs |= picture && is(t, TABS);
            under |= picture && starts(t, BELOW);
            Matcher m = TOTAL.matcher(SweetMatcher.normalise(raw.replace(",", "")));
            if (m.find() && m.group(1).length() < 7) total = Integer.parseInt(m.group(1));
            if (name(t)) all.add(t);
        }
        if (!picture && texts.size() < 3) return new Screen(true, false, false, null, false);
        if (past) cart = payment = false;
        if (!picture && !cart) {
            visit.reset();
            return new Screen(false, false, payment, null, false);
        }
        blinkit = visit.blinkit(blinkit);
        boolean suggesting = !heading && !start && (!tabs && under || visit.onlySuggestions(all));
        boolean suggestedSweet = false, ended = false, cards = false;
        String sweet = null;
        List<String> above = new ArrayList<>(), below = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            String raw = texts.get(i);
            // The veg symbol before a name is often read as an O stuck to it: "OWaffle".
            if (picture && VEG_SYMBOL.matcher(raw).find()) raw = raw.substring(1);
            String t = SweetMatcher.normalise(raw);
            if (t.length() <= 60) {
                if (starts(t, SUGGESTIONS) || picture && (starts(t, END_OF_ITEMS) || is(t, TABS))) suggesting = ended = true;
                // A bill can follow the suggestions directly, and another delivery's items can too.
                else if (!picture && (heading && starts(t, AFTER_SUGGESTIONS) || starts(t, ITEMS_START))) suggesting = false;
                // Deals above the items, but only if the items clearly start further down.
                else if (!picture && starts(t, DEALS) && startsLater(norm, i)) suggesting = true;
            }
            boolean isSweet = matcher.match(raw) != null && !(picture && is(t, TABS));
            boolean card = blinkit && card(texts, norm, i);
            cards |= card;
            if (isSweet && (suggesting || card)) { suggestedSweet = true; below.add(t); }
            if (isSweet && !suggesting && !card && sweet == null) sweet = raw.trim();
            if (name(t) && !card) { if (suggesting) below.add(t); else if (!ended) above.add(t); }
        }
        visit.saw(start, start || item, heading, cards, total);
        sweet = visit.result(heading, above, below, sweet, suggestedSweet, total);
        return new Screen(false, true, !picture && payment, sweet, visit.cleared);
    }

    private static boolean startsLater(List<String> norm, int from) {
        for (int i = from + 1; i < norm.size(); i++) if (starts(norm.get(i), ITEMS_START)) return true;
        return false;
    }

    /**
     * Whether a line of a Blinkit cart belongs to a product on offer. Those have an ADD button or say
     * "is available for", while items in the cart have a quantity and "Move to wishlist".
     */
    private static boolean card(List<String> texts, List<String> norm, int at) {
        String t = norm.get(at);
        if (t.contains(" is available for ")) return true;
        if (t.isEmpty()) return false;
        for (int step = 1; step >= -1; step -= 2) {
            for (int i = at + step; i >= 0 && i < norm.size() && Math.abs(i - at) <= 8; i += step) {
                String n = norm.get(i);
                if (n.startsWith(t + " ") && n.contains(" is available for ")) return true;
                if (n.equals("add") || n.contains("special deal unlocked")) return true;
                if (n.equals(WISHLIST) || starts(n, ITEMS_START) || starts(n, SUGGESTIONS) || starts(n, AFTER_SUGGESTIONS)
                        || starts(n, CART) || QUANTITY.matcher(texts.get(i).trim()).matches()) break;
            }
        }
        return false;
    }

    /** Text that could name something, leaving out the bill and pay rows, which stay on screen throughout. */
    private static boolean name(String t) {
        return t.length() <= 60 && t.replaceAll("[^\\p{L}]", "").length() >= 4 && !starts(t, CART) && !starts(t, BELOW)
                && !(" " + t + " ").contains(" pay ") && !starts(t, SUGGESTIONS) && !starts(t, END_OF_ITEMS);
    }

    private static boolean is(String t, String[] options) {
        for (String o : options) if (t.equals(o)) return true;
        return false;
    }

    private static boolean starts(String t, String[] options) {
        for (String o : options) if (t.equals(o) || t.startsWith(o + " ")) return true;
        return false;
    }
}
