package com.clashadmincontrol;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int NAVY = Color.rgb(16, 42, 67), TEAL = Color.rgb(29, 138, 128);
    private static final int INK = Color.rgb(34, 52, 70), MUTED = Color.rgb(102, 119, 136);
    private static final int BG = Color.rgb(243, 247, 248), WHITE = Color.WHITE;
    private static final String[] RESOURCES = {"shaddat", "gems", "gold", "elixir", "dark elixir"};
    private TransactionStore store;
    private LinearLayout page;
    private String filter = "";

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new TransactionStore(this);
        buildScreen();
    }

    @Override protected void onResume() {
        super.onResume();
        if (store != null && page != null) buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(14), dp(18), dp(34));
        page.setBackgroundColor(BG);
        scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(scroll);

        TextView eyebrow = text("ADMIN CONSOLE  /  LOCAL DEMO", 11, TEAL, true);
        eyebrow.setLetterSpacing(.08f);
        page.addView(eyebrow);
        page.addView(text("Clash Admin Control", 27, NAVY, true), gap(2));
        page.addView(text("Review accounts and requests before changing resources.", 14, MUTED, false), gap(8));
        addSafetyBanner();
        addSettingsCard();
        addPendingSection();
        addUserSection();
        addLogSection();
        TextView footer = text("LOCAL SAMPLE DATA · NO PRODUCTION BACKEND CONNECTED", 10, MUTED, true);
        footer.setGravity(Gravity.CENTER);
        page.addView(footer, gap(18));
    }

    private void addSafetyBanner() {
        LinearLayout card = card();
        card.setBackground(round(Color.rgb(255, 246, 225), 16));
        card.addView(text("Human verification required", 16, Color.rgb(130, 81, 10), true));
        card.addView(text("Payment notices only create a pending review item. A notification is not proof of payment and can never trigger a credit by itself. Verify payment and player ID independently, then confirm manually.", 13, Color.rgb(103, 75, 28), false), gap(6));
        page.addView(card, gap(14));
    }

    private void addSettingsCard() {
        LinearLayout card = card();
        card.addView(sectionTitle("SETTINGS"));
        card.addView(text("USD → shaddat rate", 13, MUTED, true), gap(10));
        LinearLayout rateRow = new LinearLayout(this);
        rateRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText rate = input(store.get("usd_rate", "100"), "shaddat per USD");
        rate.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        rateRow.addView(rate, new LinearLayout.LayoutParams(0, dp(48), 1));
        rateRow.addView(text(" shaddat / USD", 13, INK, true), margin(8, 0, 0, 0));
        card.addView(rateRow, gap(6));
        card.addView(text("Used only to prefill a proposed quantity. Review and edit it before any local demo credit.", 12, MUTED, false), gap(4));

        EditText packageInput = input(store.get("target_package", ""), "Source app package name (optional)");
        packageInput.setSingleLine(true);
        card.addView(text("Notification source package", 13, MUTED, true), gap(12));
        card.addView(packageInput, gap(4));
        card.addView(text("No game or payment app is assumed. Enter the exact verified package name; blank disables capture.", 12, MUTED, false), gap(4));

        Switch capture = new Switch(this);
        capture.setText("Auto-notification capture (queue only)");
        capture.setTextColor(INK);
        capture.setTextSize(14);
        capture.setChecked(store.getBoolean("capture_enabled", false));
        card.addView(capture, gap(10));
        card.addView(text("Capture never auto-credits. Notification text stays in local review data.", 12, MUTED, false), gap(2));

        Button save = button("Save settings", TEAL);
        card.addView(save, gap(12));
        Button permission = button("Open notification access settings", NAVY);
        card.addView(permission, gap(8));
        boolean enabled = listenerEnabled();
        card.addView(text(enabled ? "Notification access: enabled" : "Notification access: not enabled", 12, enabled ? TEAL : MUTED, true), gap(8));
        save.setOnClickListener(v -> {
            try { if (Double.parseDouble(rate.getText().toString().trim()) <= 0) throw new NumberFormatException(); }
            catch (Exception ex) { rate.setError("Enter a positive rate"); return; }
            store.put("usd_rate", rate.getText().toString().trim());
            store.put("target_package", packageInput.getText().toString().trim());
            store.putBoolean("capture_enabled", capture.isChecked());
            store.addLog("Settings saved; capture " + (capture.isChecked() ? "enabled" : "disabled") + ".");
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
            buildScreen();
        });
        permission.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
            catch (Exception e) { Toast.makeText(this, "Open Android Settings → Notifications → Notification access", Toast.LENGTH_LONG).show(); }
        });
        page.addView(card, gap(14));
    }

    private void addPendingSection() {
        JSONArray pending = store.pending();
        LinearLayout card = card();
        card.addView(sectionTitle("PENDING PAYMENT NOTICES  ·  " + pending.length()));
        card.addView(text("Parsed player ID and amount are unverified hints. Verify the source independently before confirming.", 12, MUTED, false), gap(8));
        if (pending.length() == 0) card.addView(text("No pending items.", 14, MUTED, false), gap(8));
        for (int i = pending.length() - 1; i >= 0; i--) {
            JSONObject obj = pending.optJSONObject(i);
            if (obj == null) continue;
            String key = obj.optString("key"), id = obj.optString("playerId"), amount = obj.optString("amount");
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(12), dp(10), dp(12), dp(10));
            item.setBackground(round(Color.rgb(245, 248, 250), 12));
            item.addView(text("Player ID  " + id + "     ·     USD " + amount, 14, INK, true));
            item.addView(text(obj.optString("created") + "  ·  " + obj.optString("package"), 11, MUTED, false), gap(3));
            String snippet = obj.optString("text");
            if (snippet.length() > 160) snippet = snippet.substring(0, 157) + "…";
            item.addView(text("Notice: " + snippet, 12, MUTED, false), gap(5));
            LinearLayout actions = new LinearLayout(this);
            Button review = smallButton("Review & confirm", TEAL), dismiss = smallButton("Dismiss", Color.rgb(92, 107, 121));
            actions.addView(review, new LinearLayout.LayoutParams(0, dp(42), 1));
            actions.addView(dismiss, margin(8, 0, 0, 0));
            item.addView(actions, gap(8));
            review.setOnClickListener(v -> showReviewDialog(key, id, amount));
            dismiss.setOnClickListener(v -> { store.dismiss(key); buildScreen(); });
            card.addView(item, gap(9));
        }
        page.addView(card, gap(14));
    }

    private void addUserSection() {
        LinearLayout card = card();
        card.addView(sectionTitle("PLAYER DIRECTORY"));
        EditText search = input(filter, "Search player name or 7–8 digit ID");
        search.setSingleLine(true);
        card.addView(search, gap(10));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { filter = s.toString(); renderUsers(card); }
            public void afterTextChanged(Editable e) { }
        });
        renderUsers(card);
        page.addView(card, gap(14));
    }

    private void renderUsers(LinearLayout card) {
        while (card.getChildCount() > 2) card.removeViewAt(2);
        JSONArray users = store.users();
        int shown = 0;
        for (int i = 0; i < users.length(); i++) {
            JSONObject user = users.optJSONObject(i);
            if (user == null) continue;
            String id = user.optString("id"), name = user.optString("name");
            String q = filter.toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(q) && !id.contains(q)) continue;
            shown++;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(12), dp(11), dp(12), dp(10));
            item.setBackground(round(WHITE, 12));
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(text(name, 17, NAVY, true), new LinearLayout.LayoutParams(0, -2, 1));
            String status = user.optString("status");
            head.addView(text(status, 11, status.equals("Active") ? TEAL : MUTED, true));
            item.addView(head);
            TextView playerId = text("Player ID: " + id, 13, INK, true);
            playerId.setTextIsSelectable(true);
            item.addView(playerId, gap(4));
            item.addView(text("Shaddat " + user.optLong("shaddat") + "  ·  Gems " + user.optLong("gems") + "  ·  Gold " + user.optLong("gold"), 12, MUTED, false), gap(5));
            item.addView(text("Elixir " + user.optLong("elixir") + "  ·  Dark elixir " + user.optLong("dark elixir"), 12, MUTED, false), gap(2));
            LinearLayout buttons = new LinearLayout(this);
            Button copy = smallButton("Copy ID", NAVY), grant = smallButton("Manual grant", TEAL);
            buttons.addView(copy, new LinearLayout.LayoutParams(0, dp(40), 1));
            buttons.addView(grant, margin(8, 0, 0, 0));
            item.addView(buttons, gap(9));
            copy.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("Player ID", id));
                Toast.makeText(this, "Player ID copied", Toast.LENGTH_SHORT).show();
            });
            grant.setOnClickListener(v -> showGrantDialog(id, name));
            card.addView(item, gap(9));
        }
        if (shown == 0) card.addView(text("No matching players in the sample directory.", 13, MUTED, false), gap(8));
    }

    private void addLogSection() {
        LinearLayout card = card();
        JSONArray logs = store.logs();
        card.addView(sectionTitle("LOCAL AUDIT LOG"));
        if (logs.length() == 0) card.addView(text("No actions recorded yet.", 13, MUTED, false), gap(6));
        for (int i = logs.length() - 1; i >= Math.max(0, logs.length() - 8); i--) {
            card.addView(text("•  " + logs.optString(i), 12, MUTED, false), gap(6));
        }
        page.addView(card, gap(14));
    }

    private void showReviewDialog(String key, String playerId, String amount) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(8), dp(18), 0);
        box.addView(text("Notice amount: USD " + amount + " · parsed ID: " + playerId, 14, INK, true));
        box.addView(text("Check the trusted payment record and player identity. The parser can be wrong.", 13, MUTED, false), gap(8));
        Spinner resource = spinner(RESOURCES);
        box.addView(resource, gap(8));
        long proposed = Math.max(1, Math.round(parseAmount(amount) * parseRate()));
        EditText quantity = input(String.valueOf(proposed), "Quantity to grant");
        quantity.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        box.addView(quantity, gap(8));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Review pending notice").setView(box)
                .setNegativeButton("Cancel", null).setNeutralButton("Copy player ID", null)
                .setPositiveButton("Continue to confirmation", null).create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                copyId(playerId);
                Toast.makeText(this, "Player ID copied for manual verification", Toast.LENGTH_SHORT).show();
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                long qty;
                try { qty = Long.parseLong(quantity.getText().toString().trim()); if (qty <= 0) throw new NumberFormatException(); }
                catch (Exception e) { quantity.setError("Enter a positive whole quantity"); return; }
                String res = String.valueOf(resource.getSelectedItem());
                dialog.dismiss();
                confirmCredit(key, playerId, res, qty, true);
            });
        });
        dialog.show();
    }

    private void showGrantDialog(String id, String name) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(8), dp(18), 0);
        box.addView(text("Player " + name + " · ID " + id, 14, INK, true));
        Spinner resource = spinner(RESOURCES);
        box.addView(resource, gap(8));
        EditText quantity = input("", "Whole quantity");
        quantity.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        box.addView(quantity, gap(8));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Manual resource grant").setView(box)
                .setNegativeButton("Cancel", null).setPositiveButton("Review grant", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long qty;
            try { qty = Long.parseLong(quantity.getText().toString().trim()); if (qty <= 0) throw new NumberFormatException(); }
            catch (Exception e) { quantity.setError("Enter a positive whole quantity"); return; }
            String res = String.valueOf(resource.getSelectedItem());
            dialog.dismiss();
            confirmCredit(null, id, res, qty, false);
        }));
        dialog.show();
    }

    private void confirmCredit(String pendingKey, String id, String resource, long quantity, boolean fromQueue) {
        if (!knownUser(id)) {
            new AlertDialog.Builder(this).setTitle("Player not in local sample")
                    .setMessage("ID " + id + " is not in the sample directory. No credit was applied. Resolve and verify the player through a trusted backend first.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        String message = "Confirm local demo credit?\n\nPlayer ID: " + id + "\nResource: " + resource + "\nQuantity: " + quantity
                + "\n\nThis changes only this device's sample data. Verify the payment source and player identity first.";
        new AlertDialog.Builder(this).setTitle("Final human confirmation").setMessage(message).setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm local demo credit", (d, w) -> {
                    if (fromQueue && pendingKey != null) store.confirmAndApply(pendingKey, id, resource, quantity);
                    else applyManualDemoCredit(id, resource, quantity);
                    Toast.makeText(this, "Local sample updated", Toast.LENGTH_SHORT).show();
                    buildScreen();
                }).show();
    }

    private void applyManualDemoCredit(String id, String resource, long qty) {
        JSONArray users = store.users();
        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u != null && id.equals(u.optString("id"))) {
                try { u.put(resource, u.optLong(resource, 0) + qty); }
                catch (JSONException ignored) { return; }
                break;
            }
        }
        store.put("sample_users", users.toString());
        store.addLog("Human confirmed local manual demo grant: " + qty + " " + resource + " to player " + id + ".");
    }

    private boolean knownUser(String id) {
        JSONArray users = store.users();
        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u != null && id.equals(u.optString("id"))) return true;
        }
        return false;
    }
    private double parseRate() {
        try { return Double.parseDouble(store.get("usd_rate", "100")); }
        catch (Exception e) { return 100; }
    }
    private double parseAmount(String s) {
        try { return Double.parseDouble(s.replace(',', '.')); }
        catch (Exception e) { return 0; }
    }
    private boolean listenerEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(getPackageName() + "/" + PaymentNotificationListener.class.getName());
    }
    private void copyId(String id) {
        ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("Player ID", id));
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(16)); l.setBackground(round(WHITE, 16)); return l;
    }
    private TextView sectionTitle(String s) {
        TextView t = text(s, 12, TEAL, true); t.setLetterSpacing(.06f); return t;
    }
    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private EditText input(String value, String hint) {
        EditText e = new EditText(this); e.setText(value); e.setHint(hint); e.setTextColor(INK); e.setHintTextColor(MUTED);
        e.setTextSize(14); e.setPadding(dp(12), dp(6), dp(12), dp(6)); e.setBackground(round(Color.rgb(247, 249, 250), 10)); return e;
    }
    private Spinner spinner(String[] options) {
        Spinner s = new Spinner(this); s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options)); return s;
    }
    private Button button(String label, int color) {
        Button b = new Button(this); b.setText(label); b.setTextColor(WHITE); b.setTextSize(13); b.setAllCaps(false); b.setBackground(round(color, 10)); return b;
    }
    private Button smallButton(String label, int color) { Button b = button(label, color); b.setTextSize(12); return b; }
    private android.graphics.drawable.GradientDrawable round(int color, int radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p;
    }
    private LinearLayout.LayoutParams margin(int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(42)); p.setMargins(dp(left), dp(top), dp(right), dp(bottom)); return p;
    }
    private int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
}