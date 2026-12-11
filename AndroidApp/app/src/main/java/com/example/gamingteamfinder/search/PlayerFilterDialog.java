package com.example.gamingteamfinder.search;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.gamingteamfinder.profile.GameOptions;
import com.example.gamingteamfinder.profile.OptionSpinner;

import java.util.List;

/**
 * Dialog for the Search Players filter: Game, Region, Rank and Role,
 * with Apply, Clear and Cancel buttons.
 */
public final class PlayerFilterDialog {

    /** Called with the new filter when the player taps Apply or Clear. */
    public interface Listener {
        void onFilterChanged(PlayerFilter filter);
    }

    private PlayerFilterDialog() {
    }

    public static void show(Context context, PlayerFilter current, Listener listener) {
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 20);
        form.setPadding(padding, dp(context, 8), padding, 0);

        OptionSpinner game = addField(form, "Game");
        OptionSpinner server = addField(form, "Region");
        OptionSpinner rank = addField(form, "Rank");
        OptionSpinner role = addField(form, "Role");

        game.setOptions("Any game", GameOptions.GAMES, current.game);
        server.setOptions("Any region", PlayerFilter.allServers(), current.server);
        fillRankAndRole(game.getValue(), rank, role, current.rank, current.role);

        // Rank and Role lists follow the chosen game
        game.getSpinner().setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                fillRankAndRole(game.getValue(), rank, role, rank.getValue(), role.getValue());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        new AlertDialog.Builder(context)
                .setTitle("Filter players")
                .setView(form)
                .setPositiveButton("Apply", (dialog, which) ->
                        listener.onFilterChanged(new PlayerFilter(
                                game.getValue(),
                                server.getValue(),
                                rank.getValue(),
                                role.getValue()
                        )))
                .setNeutralButton("Clear", (dialog, which) ->
                        listener.onFilterChanged(PlayerFilter.NONE))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void fillRankAndRole(
            String game,
            OptionSpinner rank,
            OptionSpinner role,
            String selectedRank,
            String selectedRole
    ) {
        List<String> ranks = game.isEmpty() ? GameOptions.allRanks() : GameOptions.ranksFor(game);
        List<String> roles = game.isEmpty() ? GameOptions.allRoles() : GameOptions.rolesFor(game);

        // Drop a choice that does not exist in the newly chosen game
        rank.setOptions("Any rank", ranks, ranks.contains(selectedRank) ? selectedRank : "");
        role.setOptions("Any role", roles, roles.contains(selectedRole) ? selectedRole : "");
    }

    private static OptionSpinner addField(LinearLayout form, String label) {
        Context context = form.getContext();

        TextView title = new TextView(context);
        title.setText(label);
        title.setTextSize(14);
        title.setPadding(0, dp(context, 12), 0, dp(context, 4));
        form.addView(title);

        Spinner spinner = new Spinner(context);
        form.addView(spinner, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 48)
        ));
        return new OptionSpinner(spinner);
    }

    private static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density);
    }
}
