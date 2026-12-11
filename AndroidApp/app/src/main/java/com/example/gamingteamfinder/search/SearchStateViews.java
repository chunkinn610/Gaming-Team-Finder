package com.example.gamingteamfinder.search;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.R;

/**
 * Loading, empty and error states for the Search screen lists.
 * Each method clears the list first, so only one state shows at a time.
 */
public final class SearchStateViews {


    private SearchStateViews() {
    }

    /** Shows a "Loading..." line. */
    public static void showLoading(LinearLayout container, String message) {
        container.removeAllViews();
        container.addView(createMessage(container.getContext(), message));
    }

    /** Shows a message such as "No players found." */
    public static void showEmpty(LinearLayout container, String message) {
        container.removeAllViews();
        container.addView(createMessage(container.getContext(), message));
    }

    /** Shows an error message with a Retry button that runs onRetry. */
    public static void showError(
            LinearLayout container,
            String message,
            Runnable onRetry
    ) {
        showMessageWithButton(container, message, "Retry", onRetry);
    }

    /** Shows a message with one button under it, e.g. "Clear filter". */
    public static void showMessageWithButton(
            LinearLayout container,
            String message,
            String buttonText,
            Runnable onClick
    ) {
        Context context = container.getContext();
        container.removeAllViews();

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        box.addView(createMessage(context, message));

        Button retry = new Button(context);
        retry.setText(buttonText);
        retry.setAllCaps(false);
        retry.setTextColor(Color.WHITE);
        retry.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.gtf_primary)));
        LinearLayout.LayoutParams retryParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        retryParams.topMargin = dp(context, 12);
        retry.setLayoutParams(retryParams);
        retry.setOnClickListener(v -> onClick.run());
        box.addView(retry);

        container.addView(box);
    }

    private static TextView createMessage(Context context, String message) {
        TextView text = new TextView(context);
        text.setText(message);
        text.setTextSize(16);
        text.setTextColor(ContextCompat.getColor(context, R.color.gtf_text_muted));
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(context, 30), 0, 0);
        text.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        return text;
    }

    private static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density);
    }
}
