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

    static Screen p(Visit v, String... t) { return Screen.readPicture(Arrays.asList(t), M, v); }
    static Screen t(Visit v, String... t) { return Screen.read(Arrays.asList(t), M, v); }

    static String[] j(String[]... parts) {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (String[] x : parts) l.addAll(Arrays.asList(x));
        return l.toArray(new String[0]);
    }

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

        // Scrolling down a clean Swiggy cart until the heading is gone.
        Visit v = new Visit();
        check("top clean", null, p(v, "Veg Biryani", "1", "+ Add Items", "COMPLETE YOUR MEAL", "Popular", "Desserts", "OWaffle Bites", "Pay ₹260").sweet);
        check("tabs at the top", null, p(v, "Popular", "Desserts", "Waffle Bites", "Iced Tea", "Pay ₹260").sweet);
        check("heading scrolled off", null, p(v, "Waffle Bites", "Iced Tea", "Pay ₹260").sweet);
        check("new suggestions", null, p(v, "Choco Lava Cake", "Brownie", "Pay ₹260").sweet);
        check("savings at the bottom", null, p(v, "Brownie", "SAVINGS CORNER", "Apply Coupon", "Free dessert", "Pay ₹260").sweet);
        check("bill went up out of sight", Screen.CHECK, p(v, "Choco Lava Cake", "Brownie", "Pay ₹306").sweet);
        check("stays until checked", Screen.CHECK, p(v, "Brownie", "SAVINGS CORNER", "Pay ₹306").sweet);
        check("sweet added from suggestions", "Brownie", p(v, "Veg Biryani", "Brownie", "+ Add Items", "COMPLETE YOUR MEAL", "Pay ₹306").sweet);
        v = new Visit();
        p(v, "Veg Biryani", "+ Add Items", "Desserts", "Waffle Bites", "Pay ₹260"); p(v, "Waffle Bites", "Iced Tea", "Pay ₹290");
        Screen ok = p(v, "Veg Biryani", "+ Add Items", "Desserts", "Waffle Bites", "Pay ₹290");
        check("a tip only needs a look", true, ok.sweet == null && ok.cleared);
        check("and is settled after", null, p(v, "Waffle Bites", "Iced Tea", "Pay ₹290").sweet);
        for (String[] bill : new String[][] {{"Pay ₹260", "Pay 7260", ""}, {"Pay 7260", "Pay ₹260", ""}, {"Pay F260", "Pay ₹260", ""},
                {"Pay ₹260", "Pay F306", "up"}, {"Pay 7260", "Pay ₹306", "up"}, {"Pay ₹1,260", "Pay ₹1,306", "up"}}) {
            v = new Visit();
            p(v, "Veg Biryani", "+ Add Items", "Waffle Bites", bill[0]);
            check("bill " + bill[0] + " then " + bill[1], bill[2].isEmpty() ? null : Screen.CHECK, p(v, "Waffle Bites", "Iced Tea", bill[1]).sweet);
        }
        // First look comes when already scrolled down: blocked until the items are seen.
        v = new Visit(); Guard late = new Guard();
        check("unsure blocks", Guard.Action.COVER_PAY_BUTTON, late.onScreen(p(v, "Waffle Bites", "Iced Tea", "Pay ₹260"), false));
        check("scrolling up frees", Guard.Action.ALLOW, late.onScreen(p(v, "Veg Biryani", "+ Add Items", "Waffle Bites", "Pay ₹260"), false));
        check("savings show it is below", null, p(new Visit(), "Waffle Bites", "SAVINGS CORNER", "Pay ₹260").sweet);
        // A long cart with a real sweet at the top.
        v = new Visit(); late = new Guard();
        late.onScreen(p(v, "Waffle Box", "Veg Biryani", "Pay ₹820"), false); late.onScroll();
        check("real sweet stays blocked", Guard.Action.COVER_PAY_BUTTON, late.onScreen(p(v, "Naan", "+ Add Items", "Iced Tea", "Pay ₹820"), false));
        v = new Visit();
        p(v, "Veg Biryani", "Naan", "Pay ₹820"); p(v, "Raita", "+ Add Items", "Iced Tea", "Pay ₹820");
        check("scrolling back up still reads items", "Waffle Box", p(v, "Naan", "Waffle Box", "Raita", "Pay ₹820").sweet);
        // Carts that give their text, such as Instamart.
        v = new Visit();
        t(v, "Paneer", "You may also like", "Kinder Joy", "Oreo Pack", "Pay ₹120");
        check("text heading scrolled off", null, t(v, "Kinder Joy", "Oreo Pack", "Bill details", "Pay ₹120").sweet);
        check("text sweet in cart", "Kinder Joy", t(v, "Paneer", "Kinder Joy", "You may also like", "Oreo Pack", "Pay ₹160").sweet);
        t(v, "Home", "Menu", "Search");
        check("leaving forgets", "Kinder Joy", t(v, "Kinder Joy", "Milk", "Pay ₹120").sweet);

        // Blinkit: deals above the items, then suggestions and a wishlist below.
        String[] deal = {"Special deals for you!", "Hide & Seek Chocolate Cookies", "₹85", "₹150", "ADD", "Yay! Special deal unlocked. Add this item to your cart"},
                napkins = {"Delivery in 20 minutes", "Shipment of 2 items", "Paper Napkins Large Pack", "50 pcs", "Move to wishlist", "1", "₹150", "₹84"},
                dark = {"Amul Dark Chocolate Bar", "35 g", "Move to wishlist", "1", "₹45"},
                like = {"You might also like", "Hershey's Kisses Cookies n Creme Assorted Chocolate Pack is available for ₹64, 33.6 g", "33.6 g", "ADD", "₹64", "Hershey's Kisses Cookies n Creme Assorted Chocolate Pack"},
                more = {"Sunfeast Dark Fantasy Choco Fill Cookies is available for ₹39, 69 g", "69 g", "ADD", "₹39", "Sunfeast Dark Fantasy Choco Fill Cookies", "2.1 lac"},
                wish = {"See all products", "Your wishlist", "Choco Chip Muffin", "Remove", "Get FREE delivery"},
                bar = {"Delivering to Home", "PAY USING", "CRED UPI", "₹155", "TOTAL", "Place Order"}, bar2 = {"PAY USING", "₹194", "TOTAL", "Place Order"};
        v = new Visit(); v.open("b");
        check("blinkit top", null, t(v, j(deal, napkins, dark, bar)).sweet);
        check("blinkit deal heading gone", null, t(v, j(Arrays.copyOfRange(deal, 1, 6), napkins, dark, like, bar)).sweet);
        check("blinkit only yay left", null, t(v, j(new String[] {"Hide & Seek Chocolate Cookies", "Yay! Special deal unlocked. Add this item to your cart"}, napkins, dark, bar)).sweet);
        check("blinkit suggestions", null, t(v, j(like, more, bar)).sweet);
        check("blinkit suggestions, no heading", null, t(v, j(more, bar)).sweet);
        check("blinkit wishlist", null, t(v, j(more, wish, bar)).sweet);
        check("blinkit wishlist, no heading", null, t(v, j(new String[] {"Choco Chip Muffin", "Remove", "Get FREE delivery"}, bar)).sweet);
        t(v, "Everything you need", "delivered at", "your doorstep");
        check("blinkit reopened part way down, same bill", null, t(v, j(more, bar)).sweet);
        check("blinkit sweet added out of sight", Screen.CHECK, t(v, j(more, bar2)).sweet);
        check("blinkit last items are not enough", Screen.CHECK, t(v, j(dark, like, bar2)).sweet);
        Screen seenAll = t(v, j(deal, napkins, bar2));
        check("blinkit whole list seen", true, seenAll.sweet == null && seenAll.cleared);
        String[] fantasy = {"Sunfeast Dark Fantasy Choco Fill Cookies", "69 g", "Move to wishlist", "1", "₹39"}, plain = {"Kinder Joy", "20 g", "1", "₹45"};
        check("blinkit real sweet", true, t(v, j(deal, napkins, fantasy, like, more, bar2)).sweet.startsWith("Sunfeast"));
        check("blinkit real sweet, heading gone", true, t(new Visit(), j(napkins, fantasy, bar2)).sweet != null);
        check("blinkit real sweet first", "Kinder Joy", t(new Visit(), j(deal, new String[] {"Delivery in 20 minutes", "Shipment of 1 item"}, plain, like, bar)).sweet);
        check("blinkit real sweet, no wishlist row", "Kinder Joy", t(new Visit(), j(napkins, plain, like, bar)).sweet);
        check("blinkit cart sweet that is also suggested", true, t(new Visit(), j(napkins, fantasy, like, more, bar)).sweet != null);
        check("blinkit second delivery", "Kinder Joy", t(new Visit(), j(deal, napkins, new String[] {"Delivery in 2 hours", "Shipment of 1 item"}, plain, like, bar)).sweet);
        v = new Visit(); v.open("b");
        check("blinkit first opened part way down", Screen.CHECK, t(v, j(more, bar)).sweet);
        check("then the sweet is found", "Kinder Joy", t(v, j(deal, napkins, plain, bar)).sweet);
        v = new Visit(); v.open("b"); t(v, j(napkins, bar));
        check("more of a normal item", null, t(v, j(napkins, bar2)).sweet);
        // A deals heading in an app whose items have no clear start must not hide them.
        check("deals heading elsewhere", "Kinder Joy", s("Special deals", "Milk", "Kinder Joy", "To Pay ₹120").sweet);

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
        String me = "in.sweetstop/in.sweetstop.GuardService", tb = "com.google/com.google.TalkBack";
        check("on from empty", me, Services.change(null, me, true));
        check("on keeps others", tb + ":" + me, Services.change(tb, me, true));
        check("on twice", tb + ":" + me, Services.change(tb + ":in.sweetstop/.GuardService", me, true));
        check("off keeps others", tb, Services.change(me + ":" + tb, me, false));
        check("off alone", "", Services.change("in.sweetstop/.GuardService", me, false));
        check("same number", true, Replies.samePhone("+91 98765 43210", "098765-43210"));
        check("other number", false, Replies.samePhone("9876543210", "+919876543211"));
        check("sender names never match", false, Replies.samePhone("AD-EXBANK", ""));
        System.out.println(run + " checks, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
