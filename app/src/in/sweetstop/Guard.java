package in.sweetstop;

/** Remembers a sweet seen in the cart so scrolling it off screen does not free the pay button. */
public final class Guard {
    public enum Action { ALLOW, COVER_PAY_BUTTON, COVER_SCREEN }

    private String held;
    private boolean scrolled;
    private int missing;

    public String held() { return held; }

    public void onScroll() { scrolled = true; }

    public void reset() { held = null; scrolled = false; missing = 0; }

    public Action onScreen(Screen s, boolean approved) {
        if (approved) { reset(); return Action.ALLOW; }
        if (s.blank) return held == null ? Action.ALLOW : Action.COVER_PAY_BUTTON;
        if (s.sweet != null) {
            held = s.sweet;
            scrolled = false;
            missing = 0;
            return Action.COVER_PAY_BUTTON;
        }
        if (held == null) return Action.ALLOW;
        if (s.cleared) { reset(); return Action.ALLOW; }
        if (s.cart) {
            // Gone without any scrolling means it was removed. News of a scroll can arrive after the
            // item has left the screen, so wait for a few looks before believing it.
            if (!scrolled && ++missing >= 3) { reset(); return Action.ALLOW; }
            return Action.COVER_PAY_BUTTON;
        }
        if (s.payment) return Action.COVER_SCREEN;
        reset(); // Left the cart. Opening it again shows the items from the top.
        return Action.ALLOW;
    }
}
