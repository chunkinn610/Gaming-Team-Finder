package com.example.gamingteamfinder.home;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;

/**
 * Counts how often the player opens each feature. Saved only on this phone
 * (SharedPreferences), never in Firestore. Quick Actions shows the top 4.
 */
public final class QuickActionUsageStore {

    private static final String PREFS = "quick_action_usage";

    private QuickActionUsageStore() {
    }

    public static void record(Context context, HomeFeature feature) {
        if (feature == null) {
            return;
        }
        SharedPreferences prefs = prefs(context);
        prefs.edit().putInt(feature.name(), prefs.getInt(feature.name(), 0) + 1).apply();
    }

    public static Map<String, Integer> counts(Context context) {
        Map<String, Integer> counts = new HashMap<>();
        for (Map.Entry<String, ?> entry : prefs(context).getAll().entrySet()) {
            if (entry.getValue() instanceof Integer) {
                counts.put(entry.getKey(), (Integer) entry.getValue());
            }
        }
        return counts;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
