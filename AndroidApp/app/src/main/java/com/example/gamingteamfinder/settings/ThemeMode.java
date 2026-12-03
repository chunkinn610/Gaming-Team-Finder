package com.example.gamingteamfinder.settings;

import androidx.appcompat.app.AppCompatDelegate;

/** Light, dark or follow-the-phone appearance, as chosen in Settings > Display. */
public enum ThemeMode {
    SYSTEM("system", "Use phone setting", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT("light", "Light", AppCompatDelegate.MODE_NIGHT_NO),
    DARK("dark", "Dark", AppCompatDelegate.MODE_NIGHT_YES);

    /** Value stored on the phone. */
    public final String key;
    /** Text shown to the user. */
    public final String label;
    /** AppCompatDelegate night mode for this choice. */
    public final int nightMode;

    ThemeMode(String key, String label, int nightMode) {
        this.key = key;
        this.label = label;
        this.nightMode = nightMode;
    }

    /** Returns the mode for a stored key, or SYSTEM when the key is missing or unknown. */
    public static ThemeMode fromKey(String key) {
        for (ThemeMode mode : values()) {
            if (mode.key.equals(key)) {
                return mode;
            }
        }
        return SYSTEM;
    }

    /** Labels in the order they appear in the picker. */
    public static String[] labels() {
        ThemeMode[] modes = values();
        String[] labels = new String[modes.length];
        for (int i = 0; i < modes.length; i++) {
            labels[i] = modes[i].label;
        }
        return labels;
    }
}
