package in.sweetstop;

import java.util.List;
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
        "add more to", "goes well with", "top picks",
    };
    private static final String[] AFTER_SUGGESTIONS = {
        "bill details", "bill summary", "to pay", "item total", "items total", "delivery in",
        "your items", "items in cart", "review your order",
    };

    private Screen(boolean blank, boolean cart, boolean payment, String sweet) {
        this.blank = blank; this.cart = cart; this.payment = payment; this.sweet = sweet;
    }

    /** In a picture of a cart, the item list ends at this row and suggestions follow. */
    private static final String[] END_OF_ITEMS = {"add items", "add more items", "cooking requests"};

    public static Screen read(List<String> texts, SweetMatcher matcher) { return read(texts, matcher, false); }

    /** For lines recognised in a picture of a page already known to be a cart. */
    public static Screen readPicture(List<String> lines, SweetMatcher matcher) { return read(lines, matcher, true); }

    private static Screen read(List<String> texts, SweetMatcher matcher, boolean picture) {
        boolean cart = false, payment = false, past = false, suggesting = false;
        String sweet = null;
        for (String raw : texts) {
            // The veg symbol before a name is often read as an O stuck to it: "OWaffle".
            if (picture && VEG_SYMBOL.matcher(raw).find()) raw = raw.substring(1);
            String t = SweetMatcher.normalise(raw);
            if (t.length() <= 60) {
                // Some apps merge a whole row into one label, so these can sit mid-text.
                cart |= starts(t, CART) || (" " + t + " ").contains(" pay using ")
                        || PAY_AMOUNT.matcher(t).find();
                payment |= starts(t, PAYMENT);
                past |= starts(t, PAST_ORDER);
                if (starts(t, AFTER_SUGGESTIONS)) suggesting = false;
                else if (starts(t, SUGGESTIONS)) suggesting = true;
                if (picture && starts(t, END_OF_ITEMS)) suggesting = true;
            }
            if (sweet == null && !suggesting && matcher.match(raw) != null) sweet = raw.trim();
        }
        if (picture) return new Screen(false, true, false, sweet);
        if (past) cart = payment = false;
        return new Screen(texts.size() < 3, cart, payment, cart ? sweet : null);
    }

    private static boolean starts(String t, String[] options) {
        for (String o : options) if (t.equals(o) || t.startsWith(o + " ")) return true;
        return false;
    }
}
