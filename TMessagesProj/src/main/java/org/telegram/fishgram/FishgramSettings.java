package org.telegram.fishgram;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.time.FastDateFormat;

/** Switches of the Fishgram settings page. Kept in memory because chat cells read them while drawing. */
public final class FishgramSettings {

    private static Boolean showSeconds, hideStoriesBar, hideOwnPhone;

    private FishgramSettings() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("fishgram_settings", Context.MODE_PRIVATE);
    }

    public static boolean showSeconds() {
        if (showSeconds == null) {
            showSeconds = prefs().getBoolean("show_seconds", false);
        }
        return showSeconds;
    }

    public static void setShowSeconds(boolean value) {
        prefs().edit().putBoolean("show_seconds", showSeconds = value).apply();
    }

    public static boolean hideStoriesBar() {
        if (hideStoriesBar == null) {
            hideStoriesBar = prefs().getBoolean("hide_stories_bar", false);
        }
        return hideStoriesBar;
    }

    public static void setHideStoriesBar(boolean value) {
        prefs().edit().putBoolean("hide_stories_bar", hideStoriesBar = value).apply();
    }

    public static boolean hideOwnPhone() {
        if (hideOwnPhone == null) {
            hideOwnPhone = prefs().getBoolean("hide_own_phone", false);
        }
        return hideOwnPhone;
    }

    public static void setHideOwnPhone(boolean value) {
        prefs().edit().putBoolean("hide_own_phone", hideOwnPhone = value).apply();
    }

    /** Clock format for the time under messages. */
    public static FastDateFormat messageTimeFormat() {
        final LocaleController locale = LocaleController.getInstance();
        return showSeconds() ? locale.getFormatterDayWithSeconds() : locale.getFormatterDay();
    }
}
