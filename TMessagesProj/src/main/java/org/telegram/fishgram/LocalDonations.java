package org.telegram.fishgram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Pretend donations, stored only in this app's private SharedPreferences.
 *
 * Nothing in here talks to the network: recipients are never told, and coins are not
 * Telegram Stars and have no value. Data is kept separately for each logged-in account.
 *
 * peerId follows Telegram's dialog id convention: positive for users, negative for chats.
 */
public final class LocalDonations {

    public static final class Gift {
        public final String emoji, title;
        public final int price;

        public Gift(String emoji, String title, int price) {
            this.emoji = emoji;
            this.title = title;
            this.price = price;
        }
    }

    public static final class Donation {
        public final long id, peerId, date;
        public final String peerName, emoji, title, note;
        public final int amount;
        /** Id of the local note in the chat, or 0. */
        public final int messageId;

        Donation(long id, long peerId, String peerName, String emoji, String title, int amount, String note, long date, int messageId) {
            this.id = id;
            this.peerId = peerId;
            this.peerName = peerName;
            this.emoji = emoji;
            this.title = title;
            this.amount = amount;
            this.note = note;
            this.date = date;
            this.messageId = messageId;
        }
    }

    public static final class Supported {
        public final long peerId;
        public final String name;
        public long total;

        Supported(long peerId, String name) {
            this.peerId = peerId;
            this.name = name;
        }
    }

    public static final String TIP_EMOJI = "\uD83E\uDE99";
    public static final int MAX_TIP = 1_000_000;

    public static final long START_BALANCE = 1000;
    public static final long TOP_UP = 1000;
    private static final long MAX_BALANCE = 1_000_000_000L;

    public static final Gift[] GIFTS = {
        new Gift("\uD83D\uDC9D", "Heart", 15),
        new Gift("\uD83E\uDDF8", "Teddy", 15),
        new Gift("\uD83C\uDF39", "Rose", 25),
        new Gift("\uD83D\uDC1F", "Fish", 25),
        new Gift("\uD83C\uDF82", "Cake", 50),
        new Gift("\uD83D\uDE80", "Rocket", 50),
        new Gift("\uD83C\uDFC6", "Trophy", 100),
        new Gift("\uD83D\uDC8E", "Diamond", 100),
        new Gift("\uD83E\uDE99", "Tip", 10),
        new Gift("\uD83E\uDE99", "Tip", 250),
        new Gift("\uD83E\uDE99", "Tip", 1000),
        new Gift("\uD83E\uDE99", "Tip", 5000)
    };

    private LocalDonations() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("fishgram_local", Context.MODE_PRIVATE);
    }

    private static String key(int account, String name) {
        return name + "_" + UserConfig.getInstance(account).getClientUserId();
    }

    public static boolean isEnabled() {
        return prefs().getBoolean("enabled", true);
    }

    public static void setEnabled(boolean value) {
        prefs().edit().putBoolean("enabled", value).apply();
    }

    public static boolean isUnlimited() {
        return prefs().getBoolean("unlimited", false);
    }

    public static void setUnlimited(boolean value) {
        prefs().edit().putBoolean("unlimited", value).apply();
    }

    public static long balance(int account) {
        return prefs().getLong(key(account, "balance"), START_BALANCE);
    }

    public static String balanceText(int account) {
        return isUnlimited() ? "\u221E" : Long.toString(balance(account));
    }

    public static void topUp(int account) {
        topUp(account, 0);
    }

    /** Adds enough coins, in steps of TOP_UP, to pay for the given price. */
    public static void topUp(int account, int price) {
        prefs().edit().putLong(key(account, "balance"), Math.min(MAX_BALANCE, balance(account) + topUpAmount(account, price))).apply();
    }

    public static long topUpAmount(int account, int price) {
        final long missing = Math.max(1, price - balance(account));
        return (missing + TOP_UP - 1) / TOP_UP * TOP_UP;
    }

    public static boolean canAfford(int account, int amount) {
        return isUnlimited() || balance(account) >= amount;
    }

    /** All donations of this account, newest first. */
    public static List<Donation> all(int account) {
        final ArrayList<Donation> result = new ArrayList<>();
        final String raw = prefs().getString(key(account, "sent"), null);
        if (raw == null) {
            return result;
        }
        try {
            final JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                final JSONObject o = array.getJSONObject(i);
                result.add(new Donation(
                    o.getLong("id"), o.getLong("peer"), o.optString("name"), o.optString("emoji"),
                    o.optString("title"), o.getInt("amount"), o.optString("note"), o.optLong("date"), o.optInt("mid")
                ));
            }
        } catch (JSONException e) {
            FileLog.e(e);
        }
        return result;
    }

    public static List<Donation> forPeer(int account, long peerId) {
        final ArrayList<Donation> result = new ArrayList<>();
        for (Donation donation : all(account)) {
            if (donation.peerId == peerId) {
                result.add(donation);
            }
        }
        return result;
    }

    /** Returns false, changing nothing, when there are not enough coins. */
    public static boolean send(int account, long peerId, Gift gift, String note, int messageId) {
        if (!canAfford(account, gift.price)) {
            return false;
        }
        final List<Donation> list = all(account);
        long id = 1;
        for (Donation donation : list) {
            id = Math.max(id, donation.id + 1);
        }
        list.add(0, new Donation(
            id, peerId, peerName(account, peerId), gift.emoji, gift.title, gift.price,
            note == null ? "" : note.trim(), System.currentTimeMillis(), messageId
        ));
        final SharedPreferences.Editor editor = prefs().edit().putString(key(account, "sent"), toJson(list));
        if (!isUnlimited()) {
            editor.putLong(key(account, "balance"), balance(account) - gift.price);
        }
        editor.apply();
        return true;
    }

    public static void remove(int account, long id) {
        final ArrayList<Donation> kept = new ArrayList<>();
        for (Donation donation : all(account)) {
            if (donation.id != id) {
                kept.add(donation);
            }
        }
        prefs().edit().putString(key(account, "sent"), toJson(kept)).apply();
    }

    public static void reset(int account) {
        prefs().edit().remove(key(account, "sent")).remove(key(account, "balance")).apply();
    }

    /** Everyone who got something, biggest total first. */
    public static List<Supported> top(int account) {
        final ArrayList<Supported> result = new ArrayList<>();
        for (Donation donation : all(account)) {
            Supported found = null;
            for (Supported supported : result) {
                if (supported.peerId == donation.peerId) {
                    found = supported;
                    break;
                }
            }
            if (found == null) {
                result.add(found = new Supported(donation.peerId, donation.peerName));
            }
            found.total += donation.amount;
        }
        result.sort((a, b) -> Long.compare(b.total, a.total));
        return result;
    }

    public static String peerName(int account, long peerId) {
        final MessagesController controller = MessagesController.getInstance(account);
        String name = null;
        if (peerId > 0) {
            final TLRPC.User user = controller.getUser(peerId);
            if (user != null) {
                name = UserObject.getUserName(user);
            }
        } else {
            final TLRPC.Chat chat = controller.getChat(-peerId);
            if (chat != null) {
                name = chat.title;
            }
        }
        return TextUtils.isEmpty(name) ? Long.toString(peerId) : name;
    }

    public static String tier(long total) {
        if (total >= 5000) return "\uD83E\uDD47";
        if (total >= 1000) return "\uD83E\uDD48";
        if (total >= 100) return "\uD83E\uDD49";
        return "";
    }

    public static boolean hasAny(int account, long peerId) {
        return !forPeer(account, peerId).isEmpty();
    }

    /** Short value for the profile row: tier medal, up to three gift icons and the total. */
    public static String profileSummary(int account, long peerId) {
        long total = 0;
        final LinkedHashSet<String> icons = new LinkedHashSet<>();
        for (Donation donation : forPeer(account, peerId)) {
            total += donation.amount;
            if (icons.size() < 3) {
                icons.add(donation.emoji);
            }
        }
        if (icons.isEmpty()) {
            return "";
        }
        final StringBuilder sb = new StringBuilder(tier(total)).append(' ');
        for (String icon : icons) {
            sb.append(icon);
        }
        return sb.append(' ').append(total).toString().trim();
    }

    private static String toJson(List<Donation> list) {
        final JSONArray array = new JSONArray();
        try {
            for (Donation d : list) {
                array.put(new JSONObject()
                    .put("id", d.id).put("peer", d.peerId).put("name", d.peerName).put("emoji", d.emoji)
                    .put("title", d.title).put("amount", d.amount).put("note", d.note).put("date", d.date).put("mid", d.messageId));
            }
        } catch (JSONException e) {
            FileLog.e(e);
        }
        return array.toString();
    }
}
