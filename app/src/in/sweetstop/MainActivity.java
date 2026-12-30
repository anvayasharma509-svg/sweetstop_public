package in.sweetstop;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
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

    @Override protected void onResume() { super.onResume(); draw(); }

    @Override protected void onPause() { save(); super.onPause(); }

    private void handle(Intent i) {
        if (!i.getBooleanExtra("approve", false)) return;
        if (!store.locked()) { toast("Codes start working once you lock SweetStop."); return; }
        askCode("Allow sweets for 15 minutes", () -> {
            store.approve();
            toast("Allowed for 15 minutes.");
            finish();
        });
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

        boolean on = GuardService.enabled(this);
        boolean sms = checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        text("SweetStop", 28);
        text(!on ? "Off: finish the setup below."
                : store.locked() ? "On and locked. " + store.codesLeft() + " codes left."
                : "Practice mode: sweets are blocked, but nobody gets a message.", 16);

        if (!on) button("1. Turn on cart checking", () ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        if (!sms) button("2. Allow text messages", () ->
                requestPermissions(new String[] {Manifest.permission.SEND_SMS}, 1));

        if (store.locked()) {
            button("Allow sweets for 15 minutes", () -> askCode("Allow sweets for 15 minutes", () -> {
                store.approve(); toast("Allowed for 15 minutes."); }));
            button("Change settings", () -> askCode("Unlock settings", () -> { store.unlock(); draw(); }));
            return;
        }
        field("Your name, as used in messages", "name", InputType.TYPE_CLASS_TEXT);
        field("Phone number to message (1)", "phone1", InputType.TYPE_CLASS_PHONE);
        field("Phone number to message (2)", "phone2", InputType.TYPE_CLASS_PHONE);
        field("Also allow (separate with commas)", "allow", InputType.TYPE_CLASS_TEXT);
        field("Also block (separate with commas)", "block", InputType.TYPE_CLASS_TEXT);
        button("Send a test message", () -> {
            save();
            int n = Alerts.send(this, store, "SweetStop test: you'll get a message like this if "
                    + (store.get("name").isEmpty() ? "I try" : store.get("name") + " tries") + " to order sweets.");
            toast(n == 0 ? "Not sent. Check the numbers and the permission." : "Sending to " + n + ".");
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
            if (!on || !sms || store.get("phone1").isEmpty()) {
                toast("First finish steps 1 and 2 and add a phone number.");
                return;
            }
            new AlertDialog.Builder(this).setTitle("Hand over the phone")
                    .setMessage("The next screen shows 20 one-time codes, once. The person approving sweets should "
                            + "photograph it on their own phone. From then on, messages are sent for real.")
                    .setPositiveButton("Show codes", (d, w) -> {
                        String codes = String.join("\n", store.lockWithNewCodes());
                        draw();
                        new AlertDialog.Builder(this).setTitle("One-time codes").setMessage(codes)
                                .setCancelable(false).setPositiveButton("Photographed", null).show();
                    }).setNegativeButton("Cancel", null).show();
        });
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
