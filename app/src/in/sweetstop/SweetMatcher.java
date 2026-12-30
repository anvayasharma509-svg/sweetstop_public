package in.sweetstop;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Decides whether one line of text names a sweet. No Android code, so it can be tested anywhere. */
public final class SweetMatcher {
    /** Removed from the text before looking for sweets. */
    private static final String[] ALLOWED = {
        "dark chocolate", "dark chocolates", "dark choco", "dark milk chocolate bar",
        "rice cake", "rice cakes", "fish cake", "fish cakes", "crab cake", "crab cakes",
    };
    private static final String[] SWEETS = {
        "chocolate", "chocolates", "choco", "chocos", "choco chip", "chocochip", "waffle", "waffles",
        "pastry", "pastries", "cake", "cakes", "cupcake", "cupcakes", "cheesecake", "cheesecakes",
        "pancake", "pancakes", "brownie", "brownies", "cookie", "cookies", "donut", "donuts",
        "doughnut", "doughnuts", "muffin", "muffins", "ice cream", "ice creams", "icecream",
        "gelato", "sundae", "kulfi", "falooda", "milkshake", "milkshakes", "thickshake", "thick shake",
        "tiramisu", "mousse", "pudding", "custard", "macaron", "macarons", "eclair", "eclairs",
        "churros", "baklava", "kunafa", "tart", "tarts", "apple pie", "banoffee", "candy", "candies",
        "toffee", "toffees", "marshmallow", "marshmallows", "lollipop", "gummies", "fudge",
        "dessert", "desserts", "mithai", "sweets", "gulab jamun", "gulab jamuns", "jamun", "rasgulla",
        "rasgullas", "rosogolla", "rasmalai", "ras malai", "jalebi", "barfi", "burfi", "ladoo",
        "laddoo", "laddu", "kaju katli", "halwa", "kheer", "payasam", "rabdi", "peda", "soan papdi",
        "shrikhand", "basundi", "mysore pak", "sandesh",
        "kinder", "oreo", "oreos", "nutella", "kitkat", "kit kat", "dairy milk", "cadbury silk",
        "cadbury gems", "5 star", "snickers", "twix", "bounty", "ferrero", "milkybar", "toblerone",
        "galaxy", "hersheys", "perk", "dark fantasy", "hide seek", "bourbon biscuits", "jim jam",
    };

    private final List<String> allowed = new ArrayList<>();
    private final List<String> sweets = new ArrayList<>();

    public SweetMatcher(Collection<String> extraAllowed, Collection<String> extraSweets) {
        // The user's own words go first so a longer personal exception wins.
        add(allowed, extraAllowed);
        for (String s : ALLOWED) allowed.add(s);
        add(sweets, extraSweets);
        for (String s : SWEETS) sweets.add(s);
    }

    private static void add(List<String> to, Collection<String> from) {
        for (String s : from) {
            String n = normalise(s);
            if (!n.isEmpty()) to.add(n);
        }
    }

    static String normalise(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("['\u2019]", "")
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    /** The word that makes this a sweet, or null. */
    public String match(String text) {
        // Long blocks are terms or offers, not item names.
        if (text == null || text.length() > 140) return null;
        String t = " " + normalise(text) + " ";
        for (String a : allowed) t = t.replace(" " + a + " ", " | ");
        for (String s : sweets) if (t.contains(" " + s + " ")) return s;
        return null;
    }
}
