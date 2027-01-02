package in.sweetstop;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.provider.Telephony;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GuardService extends AccessibilityService {
    private static final int MAX_NODES = 6000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable scan = this::scan;
    private final Guard guard = new Guard();
    /** Shared, because in automatic mode this service restarts each time a delivery app is opened. */
    private static final Visit visit = new Visit();
    private final Map<String, String> apps = new LinkedHashMap<>();
    private long lastEvent, scanAt = Long.MAX_VALUE;
    /** Practice mode only, and only in memory: the last few delivery app screens, newest first. */
    static final ArrayDeque<String> seen = new ArrayDeque<>();
    private static final boolean CAN_LOOK = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R;
    private String page = "?", lastKey = "";
    private boolean cartPage, looking;
    private long lookedAt;
    private TextRecognizer reader;
    private Store store;
    private ReplyReceiver replies;
    private WindowManager wm;
    private LinearLayout cover;
    private TextView coverText;
    private WindowManager.LayoutParams coverParams;

    @Override protected void onServiceConnected() {
        store = new Store(this);
        wm = getSystemService(WindowManager.class);
        visit.reset();
        apps.putAll(Apps.find(this));
        AccessibilityServiceInfo info = getServiceInfo();
        info.packageNames = apps.keySet().toArray(new String[0]);
        setServiceInfo(info);
        // Also listen here: some phones hold back texts from apps that aren't already running.
        if (replies == null) {
            replies = new ReplyReceiver();
            registerReceiver(replies, new IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION),
                    Manifest.permission.BROADCAST_SMS, null);
        }
        // The cart may already be open, and then no event says so.
        if (!Watcher.frontPage.isEmpty()) page(Watcher.frontPage);
        lastEvent = SystemClock.uptimeMillis();
        scanIn(100);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() == AccessibilityEvent.TYPE_VIEW_SCROLLED) guard.onScroll();
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && e.getClassName() != null)
            page(e.getClassName().toString());
        lastEvent = SystemClock.uptimeMillis();
        if (cover == null && scanAt > lastEvent + 200) scanIn(200);
    }

    private void page(String className) {
        page = className.replaceAll(".*\\.", "");
        // Dialogs over the cart report their own names, so only another full page ends it.
        String name = page.toLowerCase(Locale.ROOT);
        if (name.contains("cart") || name.contains("checkout")) {
            if (!cartPage) visit.reset();
            cartPage = true;
        }
        else if (name.endsWith("activity")) cartPage = false;
    }

    @Override public void onInterrupt() {}

    private void scanIn(long ms) {
        handler.removeCallbacks(scan);
        scanAt = SystemClock.uptimeMillis() + ms;
        handler.postDelayed(scan, ms);
    }

    private void scan() {
        scanAt = Long.MAX_VALUE;
        List<String> texts = new ArrayList<>();
        String pkg = null;
        int[] budget = {MAX_NODES, 0, 0}; // parts left to read, parts not showing, parts withheld
        int windows = 0;
        for (AccessibilityWindowInfo w : getWindows()) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo root = w.getRoot();
            if (root == null || root.getPackageName() == null) continue;
            String p = root.getPackageName().toString();
            if (!apps.containsKey(p)) continue;
            pkg = p;
            windows++;
            collect(root, texts, budget);
        }
        if (pkg == null) {
            guard.reset();
            visit.reset();
            hide();
            // The new screen may not be ready yet, so look again. In automatic mode this only runs while
            // a delivery app is in front, so keep looking however slowly it opens.
            if (SystemClock.uptimeMillis() - lastEvent < 8000 || Reading.automatic(this)) {
                // Android can keep returning a saved list of windows from before the app opened. Setting
                // the service's details again, unchanged, makes it drop that list.
                setServiceInfo(getServiceInfo());
                scanIn(500);
            }
            return;
        }
        visit.open(pkg);
        // Keep looking while a delivery app is open: the last event can arrive before its screen
        // is readable, and leaving the app sends no event here at all.
        scanIn(cover == null ? 1500 : 700);

        if (texts.size() >= 3) {
            cartPage = false;
        } else if (cartPage && CAN_LOOK) {
            // This cart gives no text (Swiggy's food cart), so read it from a picture instead.
            final String app = pkg;
            look(app);
            return;
        }
        Screen screen = Screen.read(texts, store.matcher(), visit);
        remember(apps.get(pkg) + " / " + page + "\nLines " + texts.size() + ", cart " + (screen.cart ? "yes" : "no")
                + ", sweet " + (screen.sweet == null ? "none" : screen.sweet) + "\nWindows " + windows
                + ", parts " + (MAX_NODES - budget[0]) + ", not showing " + budget[1] + ", withheld " + budget[2], texts);
        act(screen, pkg);
    }

    /** Reads the cart from a picture. The picture stays in memory and is dropped straight after. */
    private void look(String pkg) {
        if (looking && SystemClock.uptimeMillis() - lookedAt < 30000) return;
        looking = true;
        lookedAt = SystemClock.uptimeMillis();
        long started = lookedAt;
        // Leave out our own cover, or it would read its own message.
        int hidden = cover == null ? 0 : cover.getHeight();
        takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
            @Override public void onSuccess(ScreenshotResult r) {
                Bitmap hard = Bitmap.wrapHardwareBuffer(r.getHardwareBuffer(), r.getColorSpace());
                Bitmap full = hard == null ? null : hard.copy(Bitmap.Config.ARGB_8888, false);
                r.getHardwareBuffer().close();
                if (full == null) { looking = false; return; }
                // The header holds the restaurant's name, which can sound like a sweet.
                int top = Math.round(full.getHeight() * 0.18f);
                Bitmap part = Bitmap.createBitmap(full, 0, top, full.getWidth(),
                        Math.max(32, full.getHeight() - top - hidden));
                // Item names stay readable at this size, and smaller pictures are read faster.
                if (part.getWidth() > 720) part = Bitmap.createScaledBitmap(part, 720,
                        Math.round(part.getHeight() * 720f / part.getWidth()), true);
                reader().process(InputImage.fromBitmap(part, 0))
                        .addOnSuccessListener(t -> looked(t, pkg, started))
                        .addOnFailureListener(e -> { looking = false; Log.w("SweetStop", "Could not read the picture", e); });
            }
            @Override public void onFailure(int code) {
                looking = false;
                remember(apps.get(pkg) + " / " + page + "\nPicture failed: " + code, new ArrayList<>());
            }
        });
    }

    private TextRecognizer reader() {
        if (reader == null) reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        return reader;
    }

    private void looked(Text result, String pkg, long started) {
        looking = false;
        if (!cartPage || started != lookedAt || !showing(pkg)) return; // Moved on meanwhile.
        List<Text.Line> found = new ArrayList<>();
        for (Text.TextBlock b : result.getTextBlocks()) found.addAll(b.getLines());
        found.removeIf(l -> l.getBoundingBox() == null);
        found.sort(Comparator.comparingInt(l -> l.getBoundingBox().top));
        List<String> lines = new ArrayList<>();
        for (Text.Line l : found) lines.add(l.getText());
        Screen screen = Screen.readPicture(lines, store.matcher(), visit);
        remember(apps.get(pkg) + " / " + page + "\nFrom a picture: lines " + lines.size() + ", sweet "
                + (screen.sweet == null ? "none" : screen.sweet), lines);
        // A picture can't tell removing from scrolling, so only reopening the cart clears it.
        guard.onScroll();
        act(screen, pkg);
    }

    private boolean showing(String pkg) {
        for (AccessibilityWindowInfo w : getWindows()) {
            AccessibilityNodeInfo root = w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION ? w.getRoot() : null;
            if (root != null && pkg.contentEquals(String.valueOf(root.getPackageName()))) return true;
        }
        return false;
    }

    private void act(Screen screen, String pkg) {
        String before = guard.held();
        Guard.Action a = guard.onScreen(screen, store.approved());
        if (a == Guard.Action.ALLOW) { hide(); return; }
        show(guard.held(), a == Guard.Action.COVER_SCREEN);
        if (!guard.held().equals(before) && (before == null || before.equals(Screen.CHECK)) && !guard.held().equals(Screen.CHECK)) Alerts.blocked(this, store, guard.held(), apps.get(pkg));
    }

    private void remember(String summary, List<String> texts) {
        if (store.locked()) { seen.clear(); return; }
        String key = page + texts.hashCode();
        if (key.equals(lastKey)) return;
        lastKey = key;
        String time = new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date());
        seen.addFirst(time + " " + summary + "\n> " + String.join(" | ", texts.subList(0, Math.min(25, texts.size()))));
        while (seen.size() > 8) seen.removeLast();
    }

    private static void collect(AccessibilityNodeInfo n, List<String> out, int[] budget) {
        if (n == null) { budget[2]++; return; }
        if (budget[0] <= 0) return;
        budget[0]--;
        // Some apps mark a container as hidden while its contents are showing, so still look inside.
        if (n.isVisibleToUser()) {
            CharSequence t = n.getText(), d = n.getContentDescription();
            if (t != null && t.length() > 0) out.add(t.toString());
            if (d != null && d.length() > 0 && !d.toString().contentEquals(t == null ? "" : t)) out.add(d.toString());
        } else {
            budget[1]++;
        }
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), out, budget);
    }

    private void show(String item, boolean full) {
        int screen = getResources().getDisplayMetrics().heightPixels;
        int height = full ? WindowManager.LayoutParams.MATCH_PARENT : Math.round(screen * 0.36f);
        String msg = item.equals(Screen.CHECK)
                ? "SweetStop hasn't seen all your items.\n\nScroll up to the first one, then down past the last one. This clears if there's no sweet."
                : "There's a sweet in your cart:\n" + item
                + (full ? "\n\nGo back and remove it to continue."
                        : "\n\nRemove it to continue. If it's only a suggestion, scroll up to your items."
                        + " If this stays, go back and open the cart again.")
                + (store.asking() == Replies.Ask.SWEET ? "\n\nAsked. Waiting for a YES by text." : "");
        if (cover == null) {
            cover = build();
            coverParams = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, height,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.OPAQUE);
            coverParams.gravity = Gravity.BOTTOM;
            coverText.setText(msg);
            wm.addView(cover, coverParams);
            return;
        }
        if (!msg.contentEquals(coverText.getText())) coverText.setText(msg);
        if (coverParams.height != height) { coverParams.height = height; wm.updateViewLayout(cover, coverParams); }
    }

    private LinearLayout build() {
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(pad, pad, pad, pad);
        box.setBackgroundColor(Color.rgb(59, 31, 43));
        box.setClickable(true); // Swallows taps meant for the pay button underneath.
        coverText = new TextView(this);
        coverText.setTextColor(Color.WHITE);
        coverText.setTextSize(17);
        coverText.setGravity(Gravity.CENTER);
        box.addView(coverText, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout row = new LinearLayout(this);
        Button back = new Button(this);
        back.setText("Go back");
        back.setOnClickListener(v -> performGlobalAction(GLOBAL_ACTION_BACK));
        Button code = new Button(this);
        code.setText("Ask to allow");
        code.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)
                .putExtra("ask", true).putExtra("item", guard.held()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)));
        row.addView(back, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(code, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    private void hide() {
        if (cover == null) return;
        wm.removeView(cover);
        cover = null;
    }

    static boolean enabled(Context c) {
        String on = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (on == null) return false;
        ComponentName me = new ComponentName(c, GuardService.class);
        for (String s : on.split(":")) if (me.equals(ComponentName.unflattenFromString(s))) return true;
        return false;
    }

    @Override public boolean onUnbind(Intent i) {
        handler.removeCallbacks(scan);
        hide();
        if (replies != null) { unregisterReceiver(replies); replies = null; }
        // Restarts also unbind; only report it when the switch itself is off.
        boolean off = !enabled(this) && !Reading.automatic(this);
        Log.i("SweetStop", "unbound, switched off=" + off);
        if (store != null && off) Alerts.turnedOff(this, store);
        return super.onUnbind(i);
    }
}
