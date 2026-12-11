package com.example.gamingteamfinder.friends;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.home.HomeCardText;

import android.content.res.ColorStateList;

/**
 * One row in the Friends list (item_friend_row): avatar, name, game and rank,
 * a message button and a "more" button. The row view is tagged with the
 * friend's uid so the screen can find and remove it later.
 */
public final class FriendRow {

    public interface Actions {
        void onOpenProfile(String friendUid);

        void onMessage(String friendUid, String displayName);

        void onMore(View anchor, String friendUid, String displayName);
    }

    private FriendRow() {
    }

    public static View create(
            Context context,
            ViewGroup parent,
            String friendUid,
            String displayName,
            String game,
            String rank,
            boolean isOnline,
            Actions actions
    ) {
        View row = LayoutInflater.from(context).inflate(R.layout.item_friend_row, parent, false);
        row.setTag(friendUid);
        row.setTag(R.id.friendName, displayName);

        TextView avatar = row.findViewById(R.id.friendAvatar);
        TextView name = row.findViewById(R.id.friendName);
        TextView detail = row.findViewById(R.id.friendDetail);
        ImageButton message = row.findViewById(R.id.friendMessageButton);
        ImageButton more = row.findViewById(R.id.friendMoreButton);

        avatar.setText(HomeCardText.initials(displayName));
        name.setText(displayName);

        String gameRank = HomeCardText.gameAndRank(game, rank);
        detail.setText(gameRank.isEmpty() ? (isOnline ? "Online" : "Offline") : gameRank);

        if (!isOnline) {
            // Offline friends use the quieter grey style.
            avatar.setBackgroundResource(R.drawable.bg_circle_surface_alt);
            avatar.setTextColor(ContextCompat.getColor(context, R.color.gtf_text_muted));
            message.setBackgroundResource(R.drawable.bg_circle_surface_alt);
            ImageViewCompat.setImageTintList(message, ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.gtf_text_muted)));
        }

        row.findViewById(R.id.friendRowBody)
                .setOnClickListener(v -> actions.onOpenProfile(friendUid));
        message.setOnClickListener(v -> actions.onMessage(friendUid, displayName));
        more.setOnClickListener(v -> actions.onMore(v, friendUid, displayName));

        return row;
    }

    /** The name stored on a row by {@link #create}, or null for other views. */
    public static String nameOf(View row) {
        Object value = row.getTag(R.id.friendName);
        return value instanceof String ? (String) value : null;
    }

    /**
     * Shows the line above every visible row except the first, and hides the
     * card when it has no visible rows.
     */
    public static void refreshCard(ViewGroup card) {
        boolean first = true;
        for (int i = 0; i < card.getChildCount(); i++) {
            View child = card.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            View divider = child.findViewById(R.id.friendDivider);
            if (divider != null) {
                divider.setVisibility(first ? View.GONE : View.VISIBLE);
            }
            first = false;
        }
        card.setVisibility(first ? View.GONE : View.VISIBLE);
    }
}
