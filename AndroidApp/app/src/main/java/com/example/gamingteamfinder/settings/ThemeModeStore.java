package com.example.gamingteamfinder.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** Saves the Display choice on the phone and applies it to the whole app. */
public final class ThemeModeStore {

    private static final String PREFS = "display_settings";
    private static final String KEY_THEME_MODE = "theme_mode";

    private ThemeModeStore() {
    }

    public static ThemeMode get(Context context) {
        return ThemeMode.fromKey(prefs(context).getString(KEY_THEME_MODE, null));
    }

    /** Saves the choice and switches open screens to it right away. */
    public static void set(Context context, ThemeMode mode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.key).apply();
        AppCompatDelegate.setDefaultNightMode(mode.nightMode);
    }

    /** Call once when the app starts so the saved choice is used everywhere. */
    public static void applySaved(Context context) {
        AppCompatDelegate.setDefaultNightMode(get(context).nightMode);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
