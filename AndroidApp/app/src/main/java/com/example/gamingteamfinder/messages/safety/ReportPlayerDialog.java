package com.example.gamingteamfinder.messages.safety;

import androidx.core.content.ContextCompat;
import com.example.gamingteamfinder.R;

import android.app.Activity;
import android.graphics.Color;
import android.text.InputFilter;
import android.util.TypedValue;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Dialog to report a player: pick a reason and add optional details.
 */
public final class ReportPlayerDialog {

    private ReportPlayerDialog() {
    }

    public static void show(
            @NonNull Activity activity,
            @NonNull String playerUid,
            @Nullable String playerName,
            @NonNull String source
    ) {

        String name = playerName == null || playerName.trim().isEmpty()
                ? "this player"
                : playerName;

        int padding = dp(activity, 20);

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, dp(activity, 8), padding, 0);

        TextView hint = new TextView(activity);
        hint.setText("Why are you reporting " + name + "?");
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        hint.setTextColor(ContextCompat.getColor(activity, R.color.gtf_text_muted));
        content.addView(hint);

        RadioGroup reasons = new RadioGroup(activity);
        reasons.setPadding(0, dp(activity, 8), 0, dp(activity, 8));

        for (ReportReason reason : ReportReason.values()) {
            RadioButton option = new RadioButton(activity);
            option.setId(reason.ordinal() + 1);
            option.setText(reason.label);
            reasons.addView(option);
        }

        content.addView(reasons);

        EditText details = new EditText(activity);
        details.setHint("More details (optional)");
        details.setMinLines(2);
        details.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(ReportRepository.MAX_DETAILS_LENGTH)
        });
        content.addView(details);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Report " + name)
                .setView(content)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send report", null)
                .create();

        // Set the click listener after show() so the dialog stays open
        // when no reason is picked
        dialog.setOnShowListener(shown ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {

                    int checkedId = reasons.getCheckedRadioButtonId();

                    if (checkedId == -1) {
                        toast(activity, "Please pick a reason.");
                        return;
                    }

                    ReportReason reason = ReportReason.values()[checkedId - 1];

                    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

                    if (user == null) {
                        toast(activity, "Please log in first.");
                        return;
                    }

                    v.setEnabled(false);

                    ReportRepository.submit(
                            FirebaseFirestore.getInstance(),
                            user.getUid(),
                            playerUid,
                            playerName,
                            reason,
                            details.getText().toString(),
                            source,
                            new ReportRepository.SubmitCallback() {
                                @Override
                                public void onSubmitted() {
                                    dialog.dismiss();
                                    toast(activity, "Thanks. Your report was sent.");
                                }

                                @Override
                                public void onAlreadyReported() {
                                    dialog.dismiss();
                                    toast(activity, "You already reported this player.");
                                }

                                @Override
                                public void onFailure(@NonNull Exception e) {
                                    v.setEnabled(true);
                                    toast(activity, "Could not send the report. Please try again.");
                                }
                            }
                    );
                })
        );

        dialog.show();
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private static void toast(Activity activity, String message) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
