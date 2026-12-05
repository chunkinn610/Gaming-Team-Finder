package com.example.gamingteamfinder.notifications;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;

/**
 * Shared look for the request cards (Notifications and the Friends Requests tab):
 * a bordered card with an avatar, a title, a short subtitle, an unread dot and
 * a row of buttons. Colors come from the app palette so they follow light and dark mode.
 */
final class NotificationCardStyle {

    private NotificationCardStyle() {
    }

    static int titleColor(Context context) {
        return ContextCompat.getColor(context, R.color.gtf_text);
    }

    static int subtitleColor(Context context) {
        return ContextCompat.getColor(context, R.color.gtf_text_muted);
    }

    static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density);
    }

    static LinearLayout newCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);

        int padding = dp(context, 16);
        card.setPadding(padding, padding, padding, padding);
        card.setBackgroundResource(R.drawable.bg_card);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, dp(context, 12));
        card.setLayoutParams(params);

        return card;
    }

    /** Avatar, text column and unread dot. Returns the text column to fill. */
    static LinearLayout addHeader(Context context, LinearLayout card, TextView avatar) {
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        header.addView(avatar);

        LinearLayout text = new LinearLayout(context);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        textParams.setMargins(dp(context, 12), 0, dp(context, 8), 0);
        header.addView(text, textParams);

        View dot = new View(context);
        dot.setBackgroundResource(R.drawable.bg_dot);
        dot.setBackgroundTintList(ContextCompat.getColorStateList(context, R.color.gtf_primary));
        header.addView(dot, new LinearLayout.LayoutParams(dp(context, 8), dp(context, 8)));

        card.addView(header);
        return text;
    }

    static TextView newAvatar(Context context) {
        TextView avatar = new TextView(context);
        avatar.setGravity(Gravity.CENTER);
        avatar.setText("?");
        avatar.setTextSize(16);
        avatar.setTypeface(null, Typeface.BOLD);
        avatar.setTextColor(ContextCompat.getColor(context, R.color.gtf_primary));
        avatar.setBackgroundResource(R.drawable.bg_circle_primary_soft);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));
        return avatar;
    }

    static TextView newTitle(Context context, String text) {
        TextView title = new TextView(context);
        title.setText(text);
        title.setTextSize(15);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(titleColor(context));
        return title;
    }

    static TextView newSubtitle(Context context, String text) {
        TextView subtitle = new TextView(context);
        subtitle.setText(text);
        subtitle.setTextSize(12);
        subtitle.setTextColor(subtitleColor(context));
        subtitle.setPadding(0, dp(context, 2), 0, 0);
        return subtitle;
    }

    static LinearLayout newButtonRow(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(context, 14);
        row.setLayoutParams(params);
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
        button.setTextSize(13);
        button.setTypeface(null, Typeface.BOLD);
        button.setStateListAnimator(null);
        button.setMinHeight(0);
        button.setMinimumHeight(0);

        if (primary) {
            button.setBackgroundResource(R.drawable.bg_button_primary_selector);
            button.setTextColor(ContextCompat.getColorStateList(context, R.color.text_on_primary_button));
        } else {
            button.setBackgroundResource(R.drawable.bg_button_outline);
            button.setTextColor(titleColor(context));
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0, dp(context, 42), 1);
        params.setMargins(
                marginStart ? dp(context, 5) : 0,
                0,
                marginEnd ? dp(context, 5) : 0,
                0
        );
        button.setLayoutParams(params);

        return button;
    }
}
