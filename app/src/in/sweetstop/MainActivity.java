package in.sweetstop;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private Store store;
    private LinearLayout page;
    private final List<Runnable> savers = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        if (b == null) handle(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); handle(i); }

    // Shows a reply as soon as it arrives.
    private final SharedPreferences.OnSharedPreferenceChangeListener changed = (p, key) -> {
        if (key != null && (key.startsWith("works_") || key.equals("approvedUntil") || key.equals("locked")
                || key.equals("askAgainAt"))) { save(); draw(); }
    };

    @Override protected void onResume() { super.onResume(); Watcher.start(this); draw(); store.listen(changed); }

    @Override protected void onPause() { store.unlisten(changed); save(); super.onPause(); }

    private void handle(Intent i) {
        if (i.getBooleanExtra("ask", false)) ask(Replies.Ask.SWEET, i.getStringExtra("item"));
    }

    private void ask(Replies.Ask ask, String item) {
        if (!store.locked()) { toast("Asking starts working once you lock SweetStop."); return; }
        if (!smsAllowed()) { toast("First tap \"Allow text messages\"."); return; }
        if (store.approved() && ask == Replies.Ask.SWEET) { toast("Sweets are already allowed."); return; }
        int wait = store.waitMinutes();
        if (wait > 0) { toast("You asked recently. You can ask again in " + wait + " min."); return; }
        boolean settings = ask == Replies.Ask.SETTINGS;
        new AlertDialog.Builder(this).setTitle(settings ? "Ask to unlock SweetStop?" : "Ask to allow a sweet?")
                .setMessage("Both contacts get a text. If either replies " + (settings
                        ? "UNLOCK, the settings open." : "YES within an hour, sweets are allowed for 15 minutes."))
                .setPositiveButton("Send", (d, w) -> {
                    toast(Alerts.ask(this, store, ask, item) ? "Asked. Now wait for a reply." : "Couldn't send the text.");
                    draw();
                }).setNegativeButton("Cancel", null).show();
    }

    private boolean smsAllowed() {
        return checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean on() { return Reading.automatic(this) || GuardService.enabled(this); }

    private String status() {
        if (!on()) return "Off: finish the setup below.";
        if (!store.locked()) return "Practice mode: sweets are blocked, but nobody gets a message.";
        if (store.approved()) return "On and locked. Sweets are allowed for a few minutes.";
        if (store.asking() != Replies.Ask.NONE) return "On and locked. Asked, waiting for a reply.";
        return "On and locked.";
    }

    private void save() { for (Runnable r : savers) r.run(); }

    private void draw() {
        savers.clear();
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad, pad, pad);
        ScrollView sv = new ScrollView(this);
        sv.setFitsSystemWindows(true);
        sv.addView(page);
        setContentView(sv);

        boolean on = on();
        boolean sms = smsAllowed();
        text("SweetStop", 28);
        text(status(), 16);
        text(Reading.automatic(this) ? "Payment apps: fine. The screen is only read in delivery apps."
                : "Payment apps may refuse to open, because the screen can be read all the time. See SETUP.md.", 14);

        if (!on) button("1. Turn on cart checking", () ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        if (!sms) button("2. Allow text messages", () ->
                requestPermissions(new String[] {Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS}, 1));

        if (store.locked()) {
            button("Ask to allow a sweet", () -> ask(Replies.Ask.SWEET, null));
            button("Ask to change settings", () -> ask(Replies.Ask.SETTINGS, null));
            if (store.codesLeft() > 0) button("Change settings with an old code", () ->
                    askCode("Unlock settings", () -> { store.unlock(); draw(); }));
            return;
        }
        field("Your name, as used in messages", "name", InputType.TYPE_CLASS_TEXT);
        field("Phone number to message (1)", "phone1", InputType.TYPE_CLASS_PHONE);
        field("Phone number to message (2)", "phone2", InputType.TYPE_CLASS_PHONE);
        field("Also allow (separate with commas)", "allow", InputType.TYPE_CLASS_TEXT);
        field("Also block (separate with commas)", "block", InputType.TYPE_CLASS_TEXT);
        text("Replies by SMS: " + works("phone1", 1) + works("phone2", 2), 14);
        button("Test replies", () -> {
            save();
            if (!smsAllowed()) { toast("First tap \"Allow text messages\"."); return; }
            toast(Alerts.ask(this, store, Replies.Ask.TEST, null) ? "Sent. Ask them to reply YES within an hour."
                    : "Not sent. Check the numbers.");
        });
        button("Show what SweetStop last read", () -> {
            String seen = String.join("\n\n", GuardService.seen);
            new AlertDialog.Builder(this).setTitle("Last delivery app screens")
                    .setMessage(seen.isEmpty() ? "Nothing yet. Open a cart in a delivery app, then come back." : seen)
                    .setPositiveButton("Close", null)
                    .setNeutralButton("Copy", (d, w) -> getSystemService(android.content.ClipboardManager.class)
                            .setPrimaryClip(android.content.ClipData.newPlainText("SweetStop", seen))).show();
        });
        button("Lock SweetStop", () -> {
            save();
            if (!on || !sms) { toast("First finish steps 1 and 2."); return; }
            if (!store.replies("phone1") && !store.replies("phone2")) {
                toast("First use Test replies, and get a YES from at least one person.");
                return;
            }
            new AlertDialog.Builder(this).setTitle("Lock SweetStop?")
                    .setMessage("From now on, messages are sent for real. Sweets and settings need a reply from one of "
                            + "your two contacts.")
                    .setPositiveButton("Lock", (d, w) -> {
                        store.lock();
                        Alerts.send(this, store, "SweetStop: " + Alerts.name(store) + " has locked SweetStop. You'll get a"
                                + " text if a sweet is blocked or SweetStop is switched off.");
                        draw();
                    }).setNegativeButton("Cancel", null).show();
        });
    }

    private String works(String key, int n) {
        return store.get(key).isEmpty() ? "" : "(" + n + ") " + (store.replies(key) ? "working  " : "not tested  ");
    }

    private void askCode(String title, Runnable ok) {
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setHint("6-digit code");
        new AlertDialog.Builder(this).setTitle(title).setView(e)
                .setPositiveButton("OK", (d, w) -> {
                    if (store.redeem(e.getText().toString())) ok.run();
                    else toast(store.lockedOut() ? "Too many tries. Wait 10 minutes." : "That code doesn't work.");
                }).setNegativeButton("Cancel", null).show();
    }

    private void text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setPadding(0, 0, 0, 24);
        page.addView(t);
    }

    private void button(String s, Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(v -> r.run());
        page.addView(b);
    }

    private void field(String label, String key, int type) {
        text(label, 14);
        EditText e = new EditText(this);
        e.setInputType(type);
        e.setText(store.get(key));
        page.addView(e);
        savers.add(() -> store.set(key, e.getText().toString()));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override public void onRequestPermissionsResult(int c, String[] p, int[] g) { draw(); }
}
