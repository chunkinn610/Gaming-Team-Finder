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

/**
 * One row in the team inbox (owner) or in Messages > Teams (asker).
 */
public final class TeamChatRow {

    private TeamChatRow() {
    }

    /**
     * @param title    main line (asker name for the owner, team name for the asker)
     * @param subtitle small line above the last message (for example "Owner")
     */
    @NonNull
    public static View create(
            @NonNull Context context,
            @NonNull TeamChat chat,
            @NonNull String viewerUid,
            @NonNull String title,
            @NonNull String subtitle,
            @NonNull View.OnClickListener onClick
    ) {
        String preview = chat.lastMessage.isEmpty() ? "No messages yet" : chat.lastMessage;
        if (viewerUid.equals(chat.lastSenderUid)) {
            preview = "You: " + preview;
        }
        // Owner side: "New" when the owner has not replied yet
        String label = chat.isOwner(viewerUid) && chat.isWaitingForOwner() ? "New" : null;

        return createRow(context, title, subtitle, preview, chat.unreadFor(viewerUid), label, onClick);
    }

    /**
     * Any chat row: avatar, title, small subtitle, last message preview,
     * an optional label (for example "New") and the unread number.
     */
    @NonNull
    public static View createRow(
            @NonNull Context context,
            @NonNull String title,
            @NonNull String subtitle,
            @NonNull String preview,
            long unread,
            @Nullable String labelText,
            @NonNull View.OnClickListener onClick
    ) {

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12));
        row.setBackgroundResource(R.drawable.bg_card);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(onClick);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dp(context, 10);
        row.setLayoutParams(rowParams);

        // Avatar with the first letter
        TextView avatar = new TextView(context);
        avatar.setText(initial(title));
        avatar.setGravity(Gravity.CENTER);
        avatar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        avatar.setTypeface(Typeface.DEFAULT_BOLD);
        avatar.setTextColor(color(context, R.color.gtf_on_primary_soft));
        avatar.setBackgroundResource(R.drawable.bg_circle_primary_soft);
        row.addView(avatar, new LinearLayout.LayoutParams(dp(context, 46), dp(context, 46)));

        LinearLayout text = new LinearLayout(context);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1
        );
        textParams.setMarginStart(dp(context, 12));
        row.addView(text, textParams);

        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(color(context, R.color.gtf_text));
        titleView.setSingleLine(true);
        text.addView(titleView);

        TextView subtitleView = new TextView(context);
        subtitleView.setText(subtitle);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subtitleView.setTextColor(color(context, R.color.gtf_primary));
        subtitleView.setSingleLine(true);
        text.addView(subtitleView);

        TextView last = new TextView(context);
        last.setText(preview);
        last.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        last.setTextColor(color(context, unread > 0 ? R.color.gtf_text : R.color.gtf_text_muted));
        if (unread > 0) {
            last.setTypeface(Typeface.DEFAULT_BOLD);
        }
        last.setSingleLine(true);
        last.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.addView(last);

        if (labelText != null) {
            row.addView(label(context, labelText));
        }

        if (unread > 0) {
            row.addView(badge(context, TeamUnreadCounts.badgeText(unread)));
        }

        return row;
    }

    private static TextView label(Context context, String value) {
        TextView label = new TextView(context);
        label.setText(value);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextColor(color(context, R.color.gtf_on_primary_soft));
        label.setBackgroundResource(R.drawable.bg_chip_primary_soft);
        label.setPadding(dp(context, 8), dp(context, 2), dp(context, 8), dp(context, 2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMarginStart(dp(context, 8));
        label.setLayoutParams(params);
        return label;
    }

    private static TextView badge(Context context, String value) {
        TextView badge = new TextView(context);
        badge.setText(value);
        badge.setGravity(Gravity.CENTER);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(color(context, R.color.gtf_on_primary));
        badge.setMinWidth(dp(context, 22));
        badge.setPadding(dp(context, 6), dp(context, 2), dp(context, 6), dp(context, 2));

        GradientDrawable background = new GradientDrawable();
        background.setColor(color(context, R.color.gtf_danger));
        background.setCornerRadius(dp(context, 11));
        badge.setBackground(background);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(context, 22)
        );
        params.setMarginStart(dp(context, 8));
        badge.setLayoutParams(params);
        return badge;
    }

    private static String initial(String name) {
        String trimmed = name.trim();
        return trimmed.isEmpty() ? "?" : trimmed.substring(0, 1).toUpperCase();
    }

    private static int color(Context context, int id) {
        return ContextCompat.getColor(context, id);
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
