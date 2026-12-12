package com.clashadmincontrol;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Captures candidate notices for review only; it never confirms or credits a transaction. */
public class PaymentNotificationListener extends NotificationListenerService {
    private static final Pattern PLAYER_ID = Pattern.compile("(?<!\\d)(\\d{7,8})(?!\\d)");
    private static final Pattern AMOUNT = Pattern.compile("(?i)(?:\\$\\s*|USD\\s*|amount\\s*[:=]?\\s*\\$?\\s*)(\\d+(?:[.,]\\d{1,2})?)");

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return;
        TransactionStore store = new TransactionStore(this);
        if (!store.getBoolean("capture_enabled", false)) return;
        String expected = store.get("target_package", "").trim();
        if (expected.isEmpty() || !expected.equals(sbn.getPackageName())) return;
        Notification notification = sbn.getNotification();
        Bundle extras = notification.extras;
        String title = extras == null ? "" : String.valueOf(extras.getCharSequence(Notification.EXTRA_TITLE, ""));
        String body = extras == null ? "" : String.valueOf(extras.getCharSequence(Notification.EXTRA_TEXT, ""));
        CharSequence big = extras == null ? null : extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (!TextUtils.isEmpty(big)) body += " " + big;
        String combined = (title + " " + body).trim();
        Matcher amountMatch = AMOUNT.matcher(combined);
        if (!amountMatch.find()) return;
        String amount = amountMatch.group(1).replace(',', '.');
        String withoutAmount = combined.substring(0, amountMatch.start()) + " " + combined.substring(amountMatch.end());
        Matcher idMatch = PLAYER_ID.matcher(withoutAmount);
        if (!idMatch.find()) return;
        String id = idMatch.group(1);
        String key = sbn.getPackageName() + ":" + sbn.getKey();
        store.enqueue(key, id, amount, sbn.getPackageName(), combined);
    }
}
