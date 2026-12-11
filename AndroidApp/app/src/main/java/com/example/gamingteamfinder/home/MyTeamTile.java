package com.example.gamingteamfinder.home;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.utils.TeamLogoHelper;

/**
 * One team in the Home "My Teams" row: round logo (with a ring when you own
 * the team), the team name and an Owner / Member chip. A red unread badge
 * sits on the logo; it stays hidden until {@link #setUnreadCount} is called
 * with a number above 0 (unread team group chat messages, filled in by the Messages area).
 */
public final class MyTeamTile {

    private static final String UNREAD_TAG = "myTeamUnreadBadge";

    private MyTeamTile() {
    }

    public static View create(Context context, String teamName, String logoId, boolean isOwner) {
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setClickable(true);
        tile.setFocusable(true);
        LinearLayout.LayoutParams tileParams =
                new LinearLayout.LayoutParams(dp(context, 96), LinearLayout.LayoutParams.WRAP_CONTENT);
        tileParams.setMargins(0, 0, dp(context, 8), 0);
        tile.setLayoutParams(tileParams);

        // Logo with room for the badge at its top right corner
        FrameLayout logoFrame = new FrameLayout(context);
        logoFrame.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 76), dp(context, 72)));

        ImageView logo = new ImageView(context);
        FrameLayout.LayoutParams logoParams =
                new FrameLayout.LayoutParams(dp(context, 68), dp(context, 68), Gravity.START | Gravity.BOTTOM);
        logo.setLayoutParams(logoParams);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setContentDescription(teamName + " logo");
        logo.setBackgroundResource(isOwner ? R.drawable.bg_team_logo_owner : R.drawable.bg_circle_surface_alt);
        if (isOwner) {
            int ring = dp(context, 3);
            logo.setPadding(ring, ring, ring, ring);
        }
        logo.setClipToOutline(true);
        logo.setImageResource(TeamLogoHelper.getDrawableId(context, logoId));
        logoFrame.addView(logo);

        TextView badge = new TextView(context);
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, dp(context, 20), Gravity.END | Gravity.TOP);
        badge.setLayoutParams(badgeParams);
        badge.setMinWidth(dp(context, 20));
        badge.setPadding(dp(context, 5), 0, dp(context, 5), 0);
        badge.setGravity(Gravity.CENTER);
        badge.setTextSize(11);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setTextColor(ContextCompat.getColor(context, R.color.gtf_on_primary));
        badge.setBackgroundResource(R.drawable.notification_badge_background);
        badge.setTag(UNREAD_TAG);
        badge.setVisibility(View.GONE);
        logoFrame.addView(badge);
        tile.addView(logoFrame);

        TextView name = new TextView(context);
        name.setText(teamName);
        name.setTextColor(ContextCompat.getColor(context, R.color.gtf_text));
        name.setTextSize(13);
        name.setTypeface(null, Typeface.BOLD);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(1);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.topMargin = dp(context, 6);
        name.setLayoutParams(nameParams);
        tile.addView(name);

        TextView chip = new TextView(context);
        chip.setText(isOwner ? "Owner" : "Member");
        chip.setTextSize(11);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setTextColor(ContextCompat.getColor(context,
                isOwner ? R.color.gtf_on_primary : R.color.gtf_text_muted));
        chip.setBackgroundResource(isOwner ? R.drawable.bg_tab_selected : R.drawable.bg_chip);
        chip.setPadding(dp(context, 10), dp(context, 2), dp(context, 10), dp(context, 2));
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chipParams.topMargin = dp(context, 4);
        chip.setLayoutParams(chipParams);
        tile.addView(chip);

        return tile;
    }

    /** Shows the unread count on a tile made by {@link #create}; 0 hides it. */
    public static void setUnreadCount(View tile, int count) {
        View badge = tile.findViewWithTag(UNREAD_TAG);
        if (!(badge instanceof TextView)) return;
        if (count <= 0) {
            badge.setVisibility(View.GONE);
        } else {
            ((TextView) badge).setText(count > 99 ? "99+" : String.valueOf(count));
            badge.setVisibility(View.VISIBLE);
        }
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
