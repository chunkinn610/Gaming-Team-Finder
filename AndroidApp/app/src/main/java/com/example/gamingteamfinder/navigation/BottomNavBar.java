package com.example.gamingteamfinder.navigation;

import android.app.Activity;
import android.content.Intent;

import com.example.gamingteamfinder.home.HomeFeature;
import com.example.gamingteamfinder.home.QuickActionUsageStore;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gamingteamfinder.HomeActivity;
import com.example.gamingteamfinder.MessagesActivity;
import com.example.gamingteamfinder.ProfileActivity;
import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.SearchPlayerActivity;
import com.example.gamingteamfinder.teams.lfg.LfgActivity;

/**
 * Adds the shared bottom navigation bar (Home, Players/Teams, LFG, Messages,
 * Profile) under a screen's layout.
 *
 * Call {@link #attach(Activity, Tab)} right after setContentView. The screen's
 * own layout is kept as it is and placed above the bar.
 */
public final class BottomNavBar {

    /** The tab to highlight. NONE when the screen is not one of the tabs. */
    public enum Tab { HOME, PLAYERS, LFG, MESSAGES, PROFILE, NONE }

    private BottomNavBar() {
    }

    public static void attach(Activity activity, Tab current) {
        attach(activity, current, false);
    }

    /**
     * For screens opened from a tab (Settings, Account, Friends, Blocked
     * Players under Profile): the tab is highlighted, and tapping it still
     * opens that tab's main screen.
     */
    public static void attachUnder(Activity activity, Tab parent) {
        attach(activity, parent, true);
    }

    private static void attach(Activity activity, Tab current, boolean subScreen) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) {
            return;
        }
        View screen = content.getChildAt(0);
        content.removeView(screen);

        LinearLayout wrapper = new LinearLayout(activity);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(ContextCompat.getColor(activity, R.color.gtf_bg));

        wrapper.addView(screen, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        View bar = LayoutInflater.from(activity)
                .inflate(R.layout.view_bottom_nav, wrapper, false);
        wrapper.addView(bar);

        content.addView(wrapper, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Keep the screen below the status bar and the bar above the
        // gesture/navigation area. Insets are handled once here.
        ViewCompat.setOnApplyWindowInsetsListener(wrapper, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        setUpButton(activity, bar, R.id.navHome, Tab.HOME, current, subScreen, HomeActivity.class);
        setUpButton(activity, bar, R.id.navPlayers, Tab.PLAYERS, current, subScreen, SearchPlayerActivity.class);
        setUpButton(activity, bar, R.id.navLfg, Tab.LFG, current, subScreen, LfgActivity.class);
        setUpButton(activity, bar, R.id.navMessages, Tab.MESSAGES, current, subScreen, MessagesActivity.class);
        setUpButton(activity, bar, R.id.navProfile, Tab.PROFILE, current, subScreen, ProfileActivity.class);
    }

    /**
     * Wires the LFG button on screens that still have their own bottom bar
     * (Home, Players/Teams, Player Detail, Messages, Profile, Friends,
     * Notifications). Those layouts include a button with id navLfg.
     */
    public static void bindLfgButton(Activity activity) {
        View button = activity.findViewById(R.id.navLfg);
        if (button == null) {
            return;
        }
        button.setOnClickListener(v -> {
            QuickActionUsageStore.record(activity, HomeFeature.LFG);
            Intent intent = new Intent(activity, LfgActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
        });
    }

    private static void setUpButton(
            Activity activity,
            View bar,
            int buttonId,
            Tab tab,
            Tab current,
            boolean subScreen,
            Class<? extends Activity> target
    ) {
        ImageButton button = bar.findViewById(buttonId);
        boolean selected = tab == current;
        int color = ContextCompat.getColor(
                activity,
                selected ? R.color.gtf_primary : R.color.gtf_text_muted
        );
        button.setImageTintList(ColorStateList.valueOf(color));

        button.setOnClickListener(v -> {
            if (selected && !subScreen) {
                return; // already on this tab's main screen
            }
            // Count it so Home's Quick Actions can show what the player uses most
            QuickActionUsageStore.record(activity, featureFor(tab));
            Intent intent = new Intent(activity, target);
            // Reuse the screen if it is already open instead of stacking a copy.
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
        });
    }

    /** The Quick Actions feature a tab opens, or null for Home. */
    private static HomeFeature featureFor(Tab tab) {
        switch (tab) {
            case PLAYERS:
                return HomeFeature.FIND_PLAYERS;
            case LFG:
                return HomeFeature.LFG;
            case MESSAGES:
                return HomeFeature.MESSAGES;
            case PROFILE:
                return HomeFeature.PROFILE;
            default:
                return null;
        }
    }
}
