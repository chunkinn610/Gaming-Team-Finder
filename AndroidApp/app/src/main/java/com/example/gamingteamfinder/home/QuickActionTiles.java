package com.example.gamingteamfinder.home;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the Quick Actions grid on Home: the 4 features the player opens
 * most, in 2 rows of 2. The first tile is highlighted.
 */
public final class QuickActionTiles {

    private final Activity activity;
    private final LinearLayout container;
    private final Map<HomeFeature, TextView> badges = new EnumMap<>(HomeFeature.class);
    private final Map<HomeFeature, String> badgeTexts = new EnumMap<>(HomeFeature.class);
    private List<HomeFeature> shown;

    public QuickActionTiles(Activity activity, LinearLayout container) {
        this.activity = activity;
        this.container = container;
    }

    /** Re-ranks from the saved counts. Does nothing if the order did not change. */
    public void refresh() {
        List<HomeFeature> top = QuickActionRanker.top(
                QuickActionUsageStore.counts(activity), QuickActionRanker.TILE_COUNT);
        if (top.equals(shown)) {
            return;
        }
        shown = top;
        container.removeAllViews();
        badges.clear();

        LayoutInflater inflater = LayoutInflater.from(activity);
        LinearLayout row = null;
        for (int i = 0; i < top.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBaselineAligned(false);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.bottomMargin = dp(12);
                container.addView(row, rowParams);
            }
            View tile = inflater.inflate(R.layout.item_quick_action, row, false);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) tile.getLayoutParams();
            if (i % 2 == 0) {
                params.setMarginEnd(dp(6));
            } else {
                params.setMarginStart(dp(6));
            }
            bind(tile, top.get(i), i == 0);
            row.addView(tile, params);
        }
        for (Map.Entry<HomeFeature, String> entry : badgeTexts.entrySet()) {
            showBadge(entry.getKey(), entry.getValue());
        }
    }

    /** Shows a count on a tile, or hides it when text is null. Kept if the tiles move. */
    public void setBadge(HomeFeature feature, String text) {
        if (text == null) {
            badgeTexts.remove(feature);
        } else {
            badgeTexts.put(feature, text);
        }
        showBadge(feature, text);
    }

    private void showBadge(HomeFeature feature, String text) {
        TextView badge = badges.get(feature);
        if (badge == null) {
            return;
        }
        badge.setText(text == null ? "" : text);
        badge.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    private void bind(View tile, HomeFeature feature, boolean featured) {
        View card = tile.findViewById(R.id.quickActionTile);
        View circle = tile.findViewById(R.id.quickActionIconCircle);
        ImageView icon = tile.findViewById(R.id.quickActionIcon);
        TextView title = tile.findViewById(R.id.quickActionTitle);
        TextView subtitle = tile.findViewById(R.id.quickActionSubtitle);

        icon.setImageResource(HomeFeatureLauncher.iconFor(feature));
        title.setText(feature.title());
        subtitle.setText(feature.subtitle());
        card.setContentDescription(feature.title());

        if (featured) {
            int onPrimary = ContextCompat.getColor(activity, R.color.gtf_on_primary);
            card.setBackgroundResource(R.drawable.bg_card_primary);
            circle.setBackgroundResource(R.drawable.bg_circle_on_primary_soft);
            icon.setImageTintList(ColorStateList.valueOf(onPrimary));
            title.setTextColor(onPrimary);
            subtitle.setTextColor(onPrimary);
        } else {
            icon.setImageTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(activity, R.color.gtf_primary)));
        }

        card.setOnClickListener(v -> HomeFeatureLauncher.open(activity, feature));
        badges.put(feature, tile.findViewById(R.id.quickActionBadge));
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
