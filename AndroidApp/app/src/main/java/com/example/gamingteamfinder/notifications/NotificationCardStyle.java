package com.example.gamingteamfinder.notifications;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;

/** Shared look for the notification cards. */
final class NotificationCardStyle {

    // Colors come from the app palette so they follow light and dark mode.
    static int cardColor(Context context) {
        return ContextCompat.getColor(context, R.color.gtf_surface);
    }

    static int titleColor(Context context) {
        return ContextCompat.getColor(context, R.color.gtf_text);
    }

    static int subtitleColor(Context context) {
        return ContextCompat.getColor(context, R.color.gtf_text_muted);
    }

    static int accentColor(Context context) {
        return ContextCompat.getColor(context, R.color.gtf_primary);
    }

    private NotificationCardStyle() {
    }

    static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density);
    }

    static LinearLayout newCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);

        int padding = dp(context, 16);
        card.setPadding(padding, padding, padding, padding);

        GradientDrawable background = new GradientDrawable();
        background.setColor(cardColor(context));
        background.setCornerRadius(dp(context, 16));
        card.setBackground(background);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, dp(context, 16));
        card.setLayoutParams(params);

        return card;
    }

    static LinearLayout newButtonRow(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    /** A button that shares the row width equally with the others. */
    static Button newRowButton(
            Context context,
            String text,
            boolean primary,
            boolean marginStart,
            boolean marginEnd
    ) {
        Button button = new Button(context);
        button.setText(text);
        button.setAllCaps(false);

        if (primary) {
            button.setTextColor(Color.WHITE);
            button.setBackgroundTintList(ColorStateList.valueOf(accentColor(context)));
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0, dp(context, 52), 1);
        params.setMargins(
                marginStart ? dp(context, 4) : 0,
                0,
                marginEnd ? dp(context, 4) : 0,
                0
        );
        button.setLayoutParams(params);

        return button;
    }
}
