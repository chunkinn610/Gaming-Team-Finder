package com.example.gamingteamfinder.settings;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

public class ThemeModeTest {

    @Test
    public void fromKey_knownKeys() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"));
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"));
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("system"));
    }

    @Test
    public void fromKey_missingOrUnknown_usesPhoneSetting() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null));
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(""));
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("blue"));
    }

    @Test
    public void nightModes_matchAppCompat() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, ThemeMode.SYSTEM.nightMode);
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, ThemeMode.LIGHT.nightMode);
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, ThemeMode.DARK.nightMode);
    }

    @Test
    public void labels_inPickerOrder() {
        assertArrayEquals(
                new String[]{"Use phone setting", "Light", "Dark"},
                ThemeMode.labels()
        );
    }
}
