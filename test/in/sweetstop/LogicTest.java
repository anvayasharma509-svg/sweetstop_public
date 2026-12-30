package in.sweetstop;

import java.util.Arrays;
import java.util.Collections;

public class LogicTest {
    static int failed, run;
    static final SweetMatcher M = new SweetMatcher(Collections.emptyList(), Collections.emptyList());

    static void check(String what, Object want, Object got) {
        run++;
        if (want == null ? got != null : !want.equals(got)) {
            failed++;
            System.out.println("FAIL " + what + ": wanted " + want + ", got " + got);
        }
    }
    static Screen s(String... t) { return Screen.read(Arrays.asList(t), M); }

    public static void main(String[] a) {
        for (String x : new String[] {"Classic Waffle", "Chocolate Truffle Pastry", "Kinder Joy 20 g", "Kinder Creamy",
                "Oreo Original Biscuits", "Hershey's Kisses", "Cadbury Dairy Milk", "Dark Chocolate Waffle",
                "Dark Chocolate Ice Cream", "Dark Fantasy Choco Fills", "Gulab Jamun (2 pc)", "KitKat", "Red-Velvet Cake"})
            check("blocks " + x, true, M.match(x) != null);
        for (String x : new String[] {"Amul Dark Chocolate 55%", "Lindt Excellence 85% Cocoa Dark Chocolate", "Bournville Rich Cocoa",
                "Paneer Tikka Biryani", "Sweet Corn", "Sweet Potato 500 g", "Rice Cakes", "Dahi", "Startup Pizza", "Pineapple"})
            check("allows " + x, null, M.match(x));
        SweetMatcher own = new SweetMatcher(Arrays.asList("Oreo"), Arrays.asList("boondi"));
        check("own allow", null, own.match("Oreo pack"));
        check("own block", "boondi", own.match("Boondi 200g"));

        check("cart sweet", "Kinder Joy", s("Milk", "Kinder Joy", "Bill details", "To Pay ₹120").sweet);
        check("clean cart", null, s("Paneer", "Amul Dark Chocolate", "Bill details", "To Pay ₹120").sweet);
        check("menu is not a cart", null, s("Desserts", "Waffle", "ADD").sweet);
        check("suggestions ignored", null, s("Paneer", "You may also like", "Kinder Joy", "Bill details", "To Pay").sweet);
        check("past order ignored", null, s("Order ID 123", "Waffle", "Bill details", "Grand total").sweet);

        String[] swiggy = {"Example Waffle House", "Hazelnut Waffle", "1", "₹90", "Add Items", "COMPLETE YOUR MEAL", "Waffle Bites"};
        for (String end : new String[] {"PAY USING", "Card PAY USING Example Bank", "Pay ₹100", "Button Pay ₹100", "Apply Coupon"}) {
            String[] all = Arrays.copyOf(swiggy, swiggy.length + 1); all[swiggy.length] = end;
            check("swiggy cart via " + end, true, s(all).sweet != null);
        }
        check("savoury swiggy cart", null, s("Example Kitchen", "Veg Biryani", "COMPLETE YOUR MEAL", "Desserts", "Brownie", "SAVINGS CORNER", "Apply Coupon", "Pay ₹100").sweet);
        check("menu mentioning pay", false, s("Waffle", "Pay later available", "ADD").cart);

        check("picture of a cart", "Hazelnut Waffle", Screen.readPicture(Arrays.asList("Hazelnut Waffle", "₹90", "+ Add Items"), M).sweet);
        check("picture ignores suggestions", null, Screen.readPicture(Arrays.asList("Veg Biryani", "+ Add Items", "Desserts", "Waffle Bites", "Pay ₹100"), M).sweet);
        check("veg symbol stuck on", "Waffle Box", Screen.readPicture(Arrays.asList("OWaffle Box"), M).sweet);
        check("OREO still read", "OREO Shake", Screen.readPicture(Arrays.asList("OREO Shake"), M).sweet);
        check("dark chocolate with symbol", null, Screen.readPicture(Arrays.asList("ODark Chocolate Bar"), M).sweet);
        Guard pic = new Guard();
        pic.onScreen(Screen.readPicture(Arrays.asList("Waffle"), M), false);
        for (int i = 0; i < 5; i++) { pic.onScroll(); check("picture stays blocked", Guard.Action.COVER_PAY_BUTTON, pic.onScreen(Screen.readPicture(Arrays.asList("Tip"), M), false)); }

        Screen bad = s("Milk", "Waffle", "To Pay ₹9"), clean = s("Milk", "Eggs", "To Pay ₹9"),
                pay = s("Payment options", "UPI", "Cards"), menu = s("Home", "Menu", "Search");
        Guard g = new Guard();
        check("block", Guard.Action.COVER_PAY_BUTTON, g.onScreen(bad, false));
        g.onScroll();
        check("scrolling away stays blocked", Guard.Action.COVER_PAY_BUTTON, g.onScreen(clean, false));
        check("payment page blocked", Guard.Action.COVER_SCREEN, g.onScreen(pay, false));
        check("leaving clears", Guard.Action.ALLOW, g.onScreen(menu, false));
        g.onScreen(bad, false);
        g.onScreen(clean, false);
        g.onScroll();
        for (int i = 0; i < 5; i++) check("late scroll stays blocked", Guard.Action.COVER_PAY_BUTTON, g.onScreen(clean, false));
        g.onScreen(bad, false);
        g.onScreen(clean, false);
        check("not cleared at once", Guard.Action.COVER_PAY_BUTTON, g.onScreen(clean, false));
        check("removing clears", Guard.Action.ALLOW, g.onScreen(clean, false));
        check("payment fine after", Guard.Action.ALLOW, g.onScreen(pay, false));
        check("code allows", Guard.Action.ALLOW, g.onScreen(bad, true));

        long t = 1_000_000_000L, min = 60_000L;
        Replies.Ask sweet = Replies.Ask.SWEET, settings = Replies.Ask.SETTINGS, test = Replies.Ask.TEST;
        for (String y : new String[] {"YES", "yes", "Yes.", " yes ok but just one", "YES!!"})
            check("reply " + y, Replies.Answer.ALLOW_SWEETS, Replies.read(sweet, t, t + min, y));
        for (String n : new String[] {"ok", "yesterday was nice", "Liked \"SweetStop: Reply YES\"", "not yes", "", "123", "UNLOCK"})
            check("not a yes: " + n, Replies.Answer.IGNORE, Replies.read(sweet, t, t + min, n));
        check("no", Replies.Answer.REFUSED, Replies.read(sweet, t, t + min, "No, wait till tomorrow"));
        check("late yes", Replies.Answer.IGNORE, Replies.read(sweet, t, t + 60 * min, "YES"));
        check("clock set back", Replies.Answer.IGNORE, Replies.read(sweet, t, t - 1, "YES"));
        check("nothing asked", Replies.Answer.IGNORE, Replies.read(Replies.Ask.NONE, t, t + min, "YES"));
        check("yes can't open settings", Replies.Answer.IGNORE, Replies.read(settings, t, t + min, "YES"));
        check("unlock opens settings", Replies.Answer.OPEN_SETTINGS, Replies.read(settings, t, t + min, "Unlock"));
        check("settings refused", Replies.Answer.REFUSED, Replies.read(settings, t, t + min, "NO"));
        check("test only tests", Replies.Answer.WORKS, Replies.read(test, t, t + min, "Yes"));
        check("same number", true, Replies.samePhone("+91 98765 43210", "098765-43210"));
        check("other number", false, Replies.samePhone("9876543210", "+919876543211"));
        check("sender names never match", false, Replies.samePhone("AD-EXBANK", ""));
        System.out.println(run + " checks, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
