package com.example.gamingteamfinder;

import com.example.gamingteamfinder.navigation.BottomNavBar;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.profile.ProfileText;
import com.example.gamingteamfinder.search.PlayerFilter;
import com.example.gamingteamfinder.search.PlayerFilterDialog;
import com.example.gamingteamfinder.search.SearchStateViews;
import com.example.gamingteamfinder.messages.safety.BlockRepository;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.view.View;
import com.example.gamingteamfinder.teamDetails.TeamDetailsActivity;
import com.example.gamingteamfinder.utils.TeamScheduleFormatter;
import com.example.gamingteamfinder.teams.TeamJoinButton;
import com.example.gamingteamfinder.utils.TeamLogoHelper;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;


import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;

public class SearchPlayerActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private LinearLayout playersContainer;
    private boolean isLoadingPlayers = false;
    private boolean showingTeams = false;
    private LinearLayout teamsContainer;
    private View playersScroll;
    private View teamsScroll;
    private TextView tabPlayersView;
    private TextView tabTeamsView;
    private Button buttonFilterView;

    // Players loaded from Firestore (without yourself and your friends).
    // The filter is applied to this list without loading again.
    private final List<DocumentSnapshot> loadedPlayers = new ArrayList<>();
    private PlayerFilter playerFilter = PlayerFilter.NONE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_player);
        BottomNavBar.attach(this, BottomNavBar.Tab.PLAYERS);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Top controls
        View buttonBack = findViewById(R.id.buttonBack);
        TextView tabPlayers = findViewById(R.id.tabPlayers);
        TextView tabTeams = findViewById(R.id.tabTeams);
        Button buttonFilter = findViewById(R.id.buttonFilter);

        playersContainer = findViewById(R.id.playersContainer);
        teamsContainer = findViewById(R.id.teamsContainer);
        playersScroll = findViewById(R.id.playersScroll);
        teamsScroll = findViewById(R.id.teamsScroll);
        tabPlayersView = tabPlayers;
        tabTeamsView = tabTeams;

        // Back
        buttonBack.setOnClickListener(v -> {

            Intent intent = new Intent(
                    SearchPlayerActivity.this,
                    HomeActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);
            finish();
        });

        // Switch tabs and swap their selected colors
        tabPlayers.setOnClickListener(v -> showTab(false));
        tabTeams.setOnClickListener(v -> showTab(true));
        showTab(false);

        // Filter (players only for now)
        buttonFilterView = buttonFilter;
        buttonFilter.setOnClickListener(v -> {
            if (showingTeams) {
                Toast.makeText(
                        SearchPlayerActivity.this,
                        "Filter works on the Players tab for now",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            PlayerFilterDialog.show(this, playerFilter, this::applyPlayerFilter);
        });


    }

    @Override
    protected void onResume() {
        super.onResume();

        if (showingTeams) {
            loadTeams();
        } else if (playersContainer != null) {
            loadPlayers();
        }
    }

    private void showTab(boolean teams) {
        showingTeams = teams;
        int onPrimary = ContextCompat.getColor(SearchPlayerActivity.this, R.color.gtf_on_primary);
        int muted = ContextCompat.getColor(SearchPlayerActivity.this, R.color.gtf_text_muted);
        // The selected tab is a filled pill; the other one is plain text
        tabPlayersView.setBackgroundResource(teams ? 0 : R.drawable.bg_tab_selected);
        tabTeamsView.setBackgroundResource(teams ? R.drawable.bg_tab_selected : 0);
        tabPlayersView.setTextColor(teams ? muted : onPrimary);
        tabTeamsView.setTextColor(teams ? onPrimary : muted);
        playersScroll.setVisibility(teams ? View.GONE : View.VISIBLE);
        teamsScroll.setVisibility(teams ? View.VISIBLE : View.GONE);
        if (teams) loadTeams();
        else if (playersContainer.getChildCount() == 0) loadPlayers();
    }

    private void loadTeams() {
        SearchStateViews.showLoading(teamsContainer, "Loading teams...");

        long teamStartTime =
                android.os.SystemClock.elapsedRealtime();
        db.collection("teams")
                .whereEqualTo("status", "open")
                .limit(20)
                .get()
                .addOnSuccessListener(snapshot -> {

                    long elapsed =
                            android.os.SystemClock.elapsedRealtime()
                                    - teamStartTime;

                    android.util.Log.d(
                            "SearchPerformance",
                            "Teams: " + snapshot.size()
                                    + " documents in " + elapsed + " ms"
                    );

                    if (!showingTeams) return;
                    teamsContainer.removeAllViews();
                    int count = 0;
                    for (DocumentSnapshot team : snapshot.getDocuments()) {
                        addTeamCard(team);
                        count++;
                    }
                    if (count == 0) {
                        SearchStateViews.showEmpty(teamsContainer, "No teams found.");
                    }
                })
                .addOnFailureListener(e -> {
                    android.util.Log.e("SearchPlayerActivity", "Failed to load teams", e);
                    if (showingTeams) {
                        SearchStateViews.showError(
                                teamsContainer,
                                "Couldn't load teams. Check your connection and try again.",
                                this::loadTeams
                        );
                    }
                });
    }

    private void addTeamCard(DocumentSnapshot team) {
        String teamId = team.getId();
        String name = team.getString("teamName");
        String game = team.getString("game");
        String mode = team.getString("gameMode");
        String minRank = team.getString("minRank");
        String maxRank = team.getString("maxRank");
        String ownerId = team.getString("ownerId");
        String start = team.getString("startTime");
        String end = team.getString("endTime");
        List<?> days = (List<?>) team.get("days");
        Long members = team.getLong("currentPlayers");
        Long maxMembers = team.getLong("maxPlayers");

        View card = getLayoutInflater().inflate(R.layout.item_team_card, teamsContainer, false);

        ((ImageView) card.findViewById(R.id.teamLogo))
                .setImageResource(TeamLogoHelper.getDrawableId(this, team.getString("logoId")));

        ImageView gameLogo = card.findViewById(R.id.teamGameLogo);
        int gameDrawable = getGameLogo(game);
        if (gameDrawable != 0) {
            gameLogo.setImageResource(gameDrawable);
            gameLogo.setContentDescription(game + " logo");
        } else {
            gameLogo.setVisibility(View.GONE);
        }

        ((TextView) card.findViewById(R.id.teamName))
                .setText(name == null ? "Unnamed Team" : name);
        ((TextView) card.findViewById(R.id.teamMode))
                .setText((mode == null ? "Game mode not set" : mode)
                        + " · " + (minRank == null ? "?" : minRank)
                        + " to " + (maxRank == null ? "?" : maxRank));
        ((TextView) card.findViewById(R.id.teamPlayers))
                .setText((members == null ? 0 : members) + "/"
                        + (maxMembers == null ? 5 : maxMembers) + " players");
        ((TextView) card.findViewById(R.id.teamMic))
                .setText(Boolean.TRUE.equals(team.getBoolean("voiceChat")) ? "Mic: Yes" : "Mic: No");
        // Play time converted to this phone's time zone.
        ((TextView) card.findViewById(R.id.teamSchedule))
                .setText(TeamScheduleFormatter.formatForViewer(
                        start, end, days, team.getString("ownerTimeZone")));

        Button join = card.findViewById(R.id.teamJoinButton);
        TeamJoinButton.bind(join, teamId, ownerId, (List<?>) team.get("memberIds"),
                members, maxMembers, "Join");

        card.findViewById(R.id.teamViewButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, TeamDetailsActivity.class);
            intent.putExtra("TEAM_ID", teamId);
            startActivity(intent);
        });

        teamsContainer.addView(card);
    }

    private void addTeamText(LinearLayout parent, String value, boolean heading) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(ContextCompat.getColor(SearchPlayerActivity.this, R.color.gtf_text));
        text.setTextSize(heading ? 16 : 13);
        if (heading) text.setTypeface(null, Typeface.BOLD);
        parent.addView(text);
    }

    private int getGameLogo(String game) {
        if (game == null) return 0;
        // Put game_logo_lol.png and game_logo_valorant.png in res/drawable.
        String name = game.equalsIgnoreCase("League of Legends")
                ? "game_logo_lol" : game.equalsIgnoreCase("Valorant")
                                    ? "game_logo_valorant" : "";
        return name.isEmpty() ? 0 : getResources().getIdentifier(name, "drawable", getPackageName());
    }

    private void loadPlayers() {

        if (isLoadingPlayers) {
            return;
        }

        isLoadingPlayers = true;

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {

            isLoadingPlayers = false;

            SearchStateViews.showEmpty(
                    playersContainer,
                    "Please log in to see other players."
            );

            return;
        }

        String currentUid = currentUser.getUid();

        // Replace old player cards with a loading message
        SearchStateViews.showLoading(playersContainer, "Loading players...");

        Set<String> friendUids = new HashSet<>();

        // First, find all friends of the current user
        db.collection("friends")
                .whereArrayContains("members", currentUid)
                .get()
                .addOnSuccessListener(friendSnapshots -> {

                    for (QueryDocumentSnapshot friendDocument : friendSnapshots) {

                        List<String> members =
                                (List<String>) friendDocument.get("members");

                        if (members != null) {

                            for (String uid : members) {

                                // Save only the OTHER user's UID
                                if (!uid.equals(currentUid)) {
                                    friendUids.add(uid);
                                }
                            }
                        }
                    }

                    // Also hide players the current user has blocked
                    BlockRepository.loadBlockedUids(db, currentUid, blockedUids -> {

                        friendUids.addAll(blockedUids);

                        // Load a limited batch of users
                        long playerStartTime =
                                android.os.SystemClock.elapsedRealtime();

                        db.collection("users")
                                .limit(100)
                                .get()
                                .addOnSuccessListener(queryDocumentSnapshots -> {

                                    long elapsed =
                                            android.os.SystemClock.elapsedRealtime()
                                                    - playerStartTime;

                                    android.util.Log.d(
                                            "SearchPerformance",
                                            "Players: " + queryDocumentSnapshots.size()
                                                    + " documents in " + elapsed + " ms"
                                    );

                                    loadedPlayers.clear();

                                    for (QueryDocumentSnapshot document
                                            : queryDocumentSnapshots) {

                                        String playerUid = document.getId();

                                        // Do not show yourself, existing friends or blocked players
                                        if (playerUid.equals(currentUid)
                                                || friendUids.contains(playerUid)) {
                                            continue;
                                        }

                                        loadedPlayers.add(document);
                                    }

                                    renderPlayers();

                                    isLoadingPlayers = false;
                                })
                                .addOnFailureListener(e -> {

                                    isLoadingPlayers = false;

                                    android.util.Log.e("SearchPlayerActivity", "Failed to load players", e);

                                    SearchStateViews.showError(
                                            playersContainer,
                                            "Couldn't load players. Check your connection and try again.",
                                            this::loadPlayers
                                    );
                                });
                    });
                })
                .addOnFailureListener(e -> {

                    isLoadingPlayers = false;

                    android.util.Log.e("SearchPlayerActivity", "Failed to load friends", e);

                    SearchStateViews.showError(
                            playersContainer,
                            "Couldn't load players. Check your connection and try again.",
                            this::loadPlayers
                    );
                });
    }

    private void addPlayerCard(
            String playerUid,
            String displayName,
            String game,
            String rank,
            String role,
            String availability
    ) {

        View card = getLayoutInflater().inflate(R.layout.item_player_card, playersContainer, false);

        ((TextView) card.findViewById(R.id.playerAvatar)).setText(getInitials(displayName));
        ((TextView) card.findViewById(R.id.playerName)).setText(displayName);
        ((TextView) card.findViewById(R.id.playerGame)).setText(game);
        ((TextView) card.findViewById(R.id.playerRank)).setText(rank);
        ((TextView) card.findViewById(R.id.playerRole)).setText(role);
        ((TextView) card.findViewById(R.id.playerAvailability)).setText(availability);

        // Tapping the card or the button opens the player's profile
        View.OnClickListener openPlayer = v -> {
            Intent intent = new Intent(
                    SearchPlayerActivity.this,
                    PlayerDetailActivity.class
            );
            intent.putExtra("PLAYER_UID", playerUid);
            startActivity(intent);
        };
        card.setOnClickListener(openPlayer);
        card.findViewById(R.id.playerViewButton).setOnClickListener(openPlayer);

        playersContainer.addView(card);
    }

    private void applyPlayerFilter(PlayerFilter filter) {
        playerFilter = filter;

        int count = filter.activeCount();
        buttonFilterView.setText(count == 0 ? "Filter" : "Filter (" + count + ")");

        renderPlayers();
    }

    /** Shows the loaded players that match the current filter. */
    private void renderPlayers() {
        playersContainer.removeAllViews();

        if (loadedPlayers.isEmpty()) {
            showNoPlayers();
            return;
        }

        int shown = 0;

        for (DocumentSnapshot document : loadedPlayers) {
            if (!playerFilter.matches(document)) {
                continue;
            }

            addPlayerCard(
                    document.getId(),
                    ProfileText.displayNameOrDefault(document.getString("displayName")),
                    getValue(document.getString("game")),
                    getValue(document.getString("rank")),
                    getValue(document.getString("role")),
                    getValue(document.getString("availability"))
            );
            shown++;
        }

        if (shown == 0) {
            SearchStateViews.showMessageWithButton(
                    playersContainer,
                    "No players match your filter.",
                    "Clear filter",
                    () -> applyPlayerFilter(PlayerFilter.NONE)
            );
        }
    }

    private void showNoPlayers() {
        SearchStateViews.showEmpty(playersContainer, "No players found.");
    }

    private String getValue(String value) {

        if (value == null
                || value.trim().isEmpty()) {

            return ProfileText.NOT_SET;
        }

        return value;
    }

    private String getInitials(
            String displayName
    ) {

        if (displayName == null
                || displayName.trim().isEmpty()
                || ProfileText.isPlaceholder(displayName)) {

            return "?";
        }

        String[] parts =
                displayName.trim().split("\\s+");

        if (parts.length >= 2) {

            return parts[0]
                    .substring(0, 1)
                    .toUpperCase()

                    + parts[1]
                    .substring(0, 1)
                    .toUpperCase();
        }

        return displayName
                .substring(0, 1)
                .toUpperCase();
    }

    private int dp(int value) {

        return (int) (
                value
                        * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}