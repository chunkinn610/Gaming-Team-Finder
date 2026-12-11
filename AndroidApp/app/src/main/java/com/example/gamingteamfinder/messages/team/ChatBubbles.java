package com.example.gamingteamfinder.messages.team;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Chat bubbles and day chips shared by the team chats (Message owner and
 * team group chat), with the same look as the friends chat: own messages
 * on the right in the accent color, received ones on the left on the card
 * color, up to 75% of the screen wide, time under each message.
 */
public final class ChatBubbles {

    private ChatBubbles() {
    }

    /**
     * @param senderName shown above a received message (group chat), or null
     */
    @NonNull
    public static View bubble(
            @NonNull Context context,
            @NonNull String message,
            @Nullable Date createdAt,
            boolean mine,
            @Nullable String senderName
    ) {
        LinearLayout group = new LinearLayout(context);
        group.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        groupParams.gravity = mine ? Gravity.END : Gravity.START;
        groupParams.setMargins(mine ? dp(context, 60) : 0, dp(context, 5),
                mine ? 0 : dp(context, 60), dp(context, 7));
        group.setLayoutParams(groupParams);

        if (!mine && senderName != null && !senderName.isEmpty()) {
            TextView name = new TextView(context);
            name.setText(senderName);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextColor(ContextCompat.getColor(context, R.color.gtf_primary));
            name.setPadding(dp(context, 6), 0, dp(context, 6), dp(context, 2));
            group.addView(name, wrap(Gravity.START));
        }

        TextView text = new TextView(context);
        text.setText(message);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        text.setMaxWidth(Math.round(context.getResources().getDisplayMetrics().widthPixels * 0.75f));
        text.setPadding(dp(context, 14), dp(context, 10), dp(context, 14), dp(context, 10));

        GradientDrawable background = new GradientDrawable();
        float round = dp(context, 18);
        float small = dp(context, 4);
        background.setCornerRadii(mine
                ? new float[]{round, round, round, round, small, small, round, round}
                : new float[]{round, round, round, round, round, round, small, small});

        if (mine) {
            background.setColor(ContextCompat.getColor(context, R.color.gtf_primary));
            text.setTextColor(ContextCompat.getColor(context, R.color.gtf_on_primary));
        } else {
            background.setColor(ContextCompat.getColor(context, R.color.gtf_surface));
            background.setStroke(dp(context, 1), ContextCompat.getColor(context, R.color.gtf_border));
            text.setTextColor(ContextCompat.getColor(context, R.color.gtf_text));
        }
        text.setBackground(background);
        group.addView(text, wrap(mine ? Gravity.END : Gravity.START));

        if (createdAt != null) {
            TextView time = new TextView(context);
            time.setText(new SimpleDateFormat("h:mm a", Locale.getDefault()).format(createdAt));
            time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            time.setTextColor(ContextCompat.getColor(context, R.color.gtf_text_muted));
            time.setPadding(dp(context, 6), dp(context, 2), dp(context, 6), 0);
            group.addView(time, wrap(mine ? Gravity.END : Gravity.START));
        }

        return group;
    }

    @NonNull
    public static View dayChip(@NonNull Context context, @NonNull String label) {
        TextView chip = new TextView(context);
        chip.setText(label);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        chip.setTextColor(ContextCompat.getColor(context, R.color.gtf_text_muted));
        chip.setBackgroundResource(R.drawable.bg_chip);
        chip.setPadding(dp(context, 12), dp(context, 4), dp(context, 12), dp(context, 4));

        LinearLayout.LayoutParams params = wrap(Gravity.CENTER_HORIZONTAL);
        params.setMargins(0, dp(context, 8), 0, dp(context, 8));
        chip.setLayoutParams(params);
        return chip;
    }

    /** "Today", "Yesterday" or the date. */
    @NonNull
    public static String dayLabel(@Nullable Date date) {
        if (date == null) {
            return "Today";
        }
        Calendar day = Calendar.getInstance();
        day.setTime(date);
        Calendar today = Calendar.getInstance();
        if (sameDay(day, today)) {
            return "Today";
        }
        today.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(day, today)) {
            return "Yesterday";
        }
        return new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(date);
    }

    /** One or two letters for an avatar circle. */
    @NonNull
    public static String initials(@Nullable String name) {
        if (name == null) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return "?";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private static LinearLayout.LayoutParams wrap(int gravity) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.gravity = gravity;
        return params;
    }

    private static int dp(Context context, int value) {
        return TeamChatRow.dp(context, value);
    }
}
