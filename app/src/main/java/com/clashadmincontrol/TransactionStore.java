package com.clashadmincontrol;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Local demo store. Replace this boundary with authenticated server calls in production. */
final class TransactionStore {
    private static final String PREFS = "clash_admin_local";
    private static final String QUEUE = "pending_transactions";
    private static final String LOGS = "audit_log";
    private static final String SEEN = "seen_notification_keys";
    private static final String USERS = "sample_users";
    private final SharedPreferences prefs;

    TransactionStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        seedUsers();
    }

    synchronized boolean enqueue(String key, String playerId, String amount, String packageName, String text) {
        JSONArray seen = array(SEEN);
        for (int i = 0; i < seen.length(); i++) if (key.equals(seen.optString(i))) return false;
        seen.put(key);
        while (seen.length() > 500) seen.remove(0);
        prefs.edit().putString(SEEN, seen.toString()).apply();
        JSONArray queue = array(QUEUE);
        JSONObject item = new JSONObject();
        try {
            item.put("key", key); item.put("playerId", playerId); item.put("amount", amount);
            item.put("package", packageName); item.put("text", text); item.put("created", now());
            queue.put(item);
            prefs.edit().putString(QUEUE, queue.toString()).apply();
            addLog("Queued payment notice for player " + playerId + "; human review required.");
            return true;
        } catch (JSONException e) { return false; }
    }

    synchronized JSONArray pending() { return array(QUEUE); }

    synchronized void confirmAndApply(String key, String playerId, String resource, long quantity) {
        JSONArray users = array(USERS);
        for (int i = 0; i < users.length(); i++) {
            JSONObject user = users.optJSONObject(i);
            if (user != null && playerId.equals(user.optString("id"))) {
                try { user.put(resource, user.optLong(resource, 0) + quantity); }
                catch (JSONException ignored) { return; }
                break;
            }
        }
        prefs.edit().putString(USERS, users.toString()).apply();
        JSONArray queue = array(QUEUE), kept = new JSONArray();
        for (int i = 0; i < queue.length(); i++) {
            JSONObject obj = queue.optJSONObject(i);
            if (obj == null || !key.equals(obj.optString("key"))) kept.put(obj);
        }
        prefs.edit().putString(QUEUE, kept.toString()).apply();
        addLog("Human confirmed local demo credit: " + quantity + " " + resource + " to player " + playerId + ".");
    }

    synchronized void dismiss(String key) {
        JSONArray queue = array(QUEUE), kept = new JSONArray();
        for (int i = 0; i < queue.length(); i++) {
            JSONObject obj = queue.optJSONObject(i);
            if (obj == null || !key.equals(obj.optString("key"))) kept.put(obj);
        }
        prefs.edit().putString(QUEUE, kept.toString()).apply();
        addLog("Pending notification dismissed: " + key + ".");
    }

    synchronized JSONArray users() { return array(USERS); }
    synchronized void addLog(String line) {
        JSONArray logs = array(LOGS); logs.put(now() + "  " + line);
        while (logs.length() > 100) logs.remove(0);
        prefs.edit().putString(LOGS, logs.toString()).apply();
    }
    synchronized JSONArray logs() { return array(LOGS); }
    String get(String key, String fallback) { return prefs.getString(key, fallback); }
    void put(String key, String value) { prefs.edit().putString(key, value).apply(); }
    boolean getBoolean(String key, boolean fallback) { return prefs.getBoolean(key, fallback); }
    void putBoolean(String key, boolean value) { prefs.edit().putBoolean(key, value).apply(); }

    private JSONArray array(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }
    private String now() { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()); }

    private void seedUsers() {
        if (prefs.contains(USERS)) return;
        JSONArray users = new JSONArray();
        String[][] seed = {
            {"58274139", "Aster", "Active", "1200", "840", "61000", "48000", "9000"},
            {"70128456", "BlueFalcon", "Active", "400", "1250", "32000", "18000", "2400"},
            {"94827105", "Cinder", "Review", "0", "300", "12500", "12000", "650"},
            {"33190742", "Driftwood", "Inactive", "80", "0", "9000", "7200", "300"},
            {"68014293", "EmberFox", "Active", "670", "520", "27000", "21000", "1500"}
        };
        try {
            for (String[] row : seed) {
                JSONObject u = new JSONObject();
                u.put("id", row[0]); u.put("name", row[1]); u.put("status", row[2]);
                u.put("shaddat", Long.parseLong(row[3])); u.put("gems", Long.parseLong(row[4]));
                u.put("gold", Long.parseLong(row[5])); u.put("elixir", Long.parseLong(row[6]));
                u.put("dark elixir", Long.parseLong(row[7])); users.put(u);
            }
        } catch (JSONException ignored) { }
        prefs.edit().putString(USERS, users.toString()).apply();
    }
}
