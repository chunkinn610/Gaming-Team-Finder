package com.example.gamingteamfinder.navigation;

import android.app.Activity;
import android.app.Application;
import android.content.res.Configuration;
import android.os.Bundle;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Keeps every screen out from under the status bar (clock, Wi-Fi, battery),
 * the camera cutout, the gesture/navigation bar and the keyboard.
 *
 * Android 15+ draws apps edge to edge, so without this the top buttons sit
 * under the status bar and are hard to tap. Registered once in
 * GamingTeamFinderApp, it pads each activity's content view by the system
 * insets and consumes them, so screens need no code of their own.
 */
public final class SystemBarInsets implements Application.ActivityLifecycleCallbacks {

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        if (content.getTag(com.example.gamingteamfinder.R.id.tagSystemBarInsets) == null) {
            content.setTag(com.example.gamingteamfinder.R.id.tagSystemBarInsets, Boolean.TRUE);
            extendRootBackground(content);
            ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
                Insets bars = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars()
                                | WindowInsetsCompat.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
                v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
                return WindowInsetsCompat.CONSUMED;
            });
        }
        matchStatusBarIcons(activity);
        ViewCompat.requestApplyInsets(content);
    }

    /**
     * The content view is padded below the status bar, so a screen's own background
     * (for example the sign-in gradient) would stop there and leave a plain strip
     * under the clock. Moving the screen root's background onto the content view
     * lets it run behind the status and navigation bars too.
     */
    private static void extendRootBackground(View content) {
        if (!(content instanceof ViewGroup) || content.getBackground() != null) {
            return;
        }
        ViewGroup group = (ViewGroup) content;
        if (group.getChildCount() == 0) {
            return;
        }
        View root = group.getChildAt(0);
        Drawable background = root.getBackground();
        if (background == null) {
            return;
        }
        root.setBackground(null);
        content.setBackground(background);
    }

    /** Dark icons on the light theme, light icons on the dark theme (follows Settings > Display). */
    private static void matchStatusBarIcons(Activity activity) {
        boolean night = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!night);
        controller.setAppearanceLightNavigationBars(!night);
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}
