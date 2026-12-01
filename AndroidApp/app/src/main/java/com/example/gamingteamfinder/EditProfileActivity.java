package com.example.gamingteamfinder;

import com.example.gamingteamfinder.profile.GameOptions;
import com.example.gamingteamfinder.profile.OptionSpinner;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.view.View;

public class EditProfileActivity extends AppCompatActivity {

    private EditText editDisplayName;
    private Spinner spinnerRegion;
    private EditText editAbout;
    private OptionSpinner gameSpinner;
    private EditText editRiotId;
    private OptionSpinner rankSpinner;
    private OptionSpinner roleSpinner;

    // Last saved rank/role, kept while the player switches games
    private String pendingRank = "";
    private String pendingRole = "";
    private EditText editAvailability;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Connect XML fields
        editDisplayName = findViewById(R.id.editDisplayName);
        spinnerRegion = findViewById(R.id.spinnerRegion);

        ArrayAdapter<String> regionAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        LeagueRegions.LABELS
                );

        regionAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerRegion.setAdapter(regionAdapter);
        editAbout = findViewById(R.id.editAbout);
        gameSpinner = new OptionSpinner(findViewById(R.id.spinnerGame));
        editRiotId = findViewById(R.id.editRiotId);
        rankSpinner = new OptionSpinner(findViewById(R.id.spinnerRank));
        roleSpinner = new OptionSpinner(findViewById(R.id.spinnerRole));

        // Empty choices until the saved profile loads
        gameSpinner.setOptions("Select game", GameOptions.GAMES, "");
        updateRankAndRoleOptions();

        // Ranks and roles depend on the chosen game
        gameSpinner.getSpinner().setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent, View view, int position, long id
                    ) {
                        // Keep the current choices if they exist in the new game
                        String rank = rankSpinner.getValue();
                        String role = roleSpinner.getValue();
                        if (!rank.isEmpty()) pendingRank = rank;
                        if (!role.isEmpty()) pendingRole = role;
                        updateRankAndRoleOptions();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );
        editAvailability = findViewById(R.id.editAvailability);

        Button buttonBack = findViewById(R.id.buttonBack);
        Button buttonSaveProfile = findViewById(R.id.buttonSaveProfile);

        loadProfile();

        buttonBack.setOnClickListener(v -> finish());

        buttonSaveProfile.setOnClickListener(v -> saveProfile());
    }

    private void loadProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        editDisplayName.setText(
                                documentSnapshot.getString("displayName")
                        );

                        String savedRegion =
                                documentSnapshot.getString("region");

                        spinnerRegion.setSelection(
                                LeagueRegions.findPosition(savedRegion)
                        );

                        editAbout.setText(
                                documentSnapshot.getString("about")
                        );

                        pendingRank = valueOrEmpty(documentSnapshot.getString("rank"));
                        pendingRole = valueOrEmpty(documentSnapshot.getString("role"));

                        gameSpinner.setOptions(
                                "Select game",
                                GameOptions.GAMES,
                                documentSnapshot.getString("game")
                        );
                        updateRankAndRoleOptions();

                        editRiotId.setText(
                                documentSnapshot.getString("riotId")
                        );


                        editAvailability.setText(
                                documentSnapshot.getString("availability")
                        );
                    }
                });
    }

    private void saveProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(
                    EditProfileActivity.this,
                    "You must be logged in to save a profile.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String displayName = editDisplayName.getText().toString().trim();
        int selectedRegion = spinnerRegion.getSelectedItemPosition();

        if (selectedRegion == 0) {
            Toast.makeText(
                    this,
                    "Please select your server and time zone",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }
        String region = LeagueRegions.LABELS[selectedRegion];
        String timeZone = LeagueRegions.getTimeZone(selectedRegion);
        String server = LeagueRegions.getServer(selectedRegion);
        String about = editAbout.getText().toString().trim();
        String game = gameSpinner.getValue();
        String riotId = editRiotId.getText().toString().trim();
        String rank = rankSpinner.getValue();
        String role = roleSpinner.getValue();
        String availability = editAvailability.getText().toString().trim();

        if (displayName.isEmpty()) {
            editDisplayName.setError("Enter a display name");
            return;
        }



        // Firestore profile
        Map<String, Object> profile = new HashMap<>();

        profile.put("uid", currentUser.getUid());
        // Profiles are visible to every signed-in user, so never store
        // the email here (and remove it if an older version saved it).
        profile.put("email", FieldValue.delete());
        profile.put("displayName", displayName);
        profile.put("region", region);
        profile.put("server", server);
        profile.put("timeZone", timeZone);
        profile.put("about", about);
        profile.put("game", game);
        profile.put("riotId", riotId);
        profile.put("rank", rank);
        profile.put("role", role);
        profile.put("availability", availability);

        db.collection("users")
                .document(currentUser.getUid())
                .set(profile, SetOptions.merge())

                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            EditProfileActivity.this,
                            "Profile saved!",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            EditProfileActivity.this,
                            "Failed to save profile: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    /**
     * Fills the Rank and Role lists for the chosen game and selects the
     * saved values when they still fit.
     */
    private void updateRankAndRoleOptions() {
        String game = gameSpinner.getValue();
        boolean hasGame = !game.isEmpty() && GameOptions.GAMES.contains(game);

        rankSpinner.setOptions(
                hasGame ? "Select rank" : "Select a game first",
                GameOptions.ranksFor(game),
                hasGame ? matchOrEmpty(pendingRank, GameOptions.ranksFor(game))
                        // A game typed in an older version: keep its saved value
                        : (game.isEmpty() ? "" : pendingRank)
        );
        roleSpinner.setOptions(
                hasGame ? "Select role" : "Select a game first",
                GameOptions.rolesFor(game),
                hasGame ? matchOrEmpty(pendingRole, GameOptions.rolesFor(game))
                        // A game typed in an older version: keep its saved value
                        : (game.isEmpty() ? "" : pendingRole)
        );
        rankSpinner.getSpinner().setEnabled(hasGame);
        roleSpinner.getSpinner().setEnabled(hasGame);
    }

    /**
     * Returns the value when it matches one of the options, or when it is
     * an older free-text value (so it is not lost). Returns "" when it
     * belongs to the other game, e.g. "Radiant" after switching to League.
     */
    private String matchOrEmpty(String value, java.util.List<String> options) {
        if (value == null || value.trim().isEmpty()) return "";
        if (GameOptions.match(value, options) != null) return value;
        boolean otherGameValue =
                GameOptions.match(value, GameOptions.allRanks()) != null
                        || GameOptions.match(value, GameOptions.allRoles()) != null;
        return otherGameValue ? "" : value;
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
