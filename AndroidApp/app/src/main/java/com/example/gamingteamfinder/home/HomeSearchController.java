package com.example.gamingteamfinder.home;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.gamingteamfinder.PlayerDetailActivity;
import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.teamDetails.TeamDetailsActivity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The search box at the top of Home. Typing filters the player's friends,
 * teams and the app's features on the phone (no Firestore reads), and the
 * results replace the Home sections until the box is cleared.
 */
public final class HomeSearchController {

    private static final int MAX_PER_GROUP = 5;

    private final Activity activity;
    private final EditText input;
    private final View clearButton;
    private final LinearLayout results;
    private final View homeSections;

    private final Map<String, HomeSearchItem> friends = new LinkedHashMap<>();
    private final List<HomeSearchItem> teams = new ArrayList<>();
    private final List<HomeSearchItem> features = HomeSearch.featureItems();

    public HomeSearchController(Activity activity, EditText input, View clearButton,
                                LinearLayout results, View homeSections) {
        this.activity = activity;
        this.input = input;
        this.clearButton = clearButton;
        this.results = results;
        this.homeSections = homeSections;

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                render();
            }
        });

        input.setOnEditorActionListener((view, actionId, event) -> {
            boolean enter = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH || enter) {
                openFirstResult();
                return true;
            }
            return false;
        });

        clearButton.setOnClickListener(v -> clear());
        render();
    }

    /** Forgets the friends list before Home loads it again. */
    public void clearFriends() {
        friends.clear();
        render();
    }

    public void addFriend(String uid, String name, String details) {
        friends.put(uid, HomeSearchItem.friend(uid, name, details));
        render();
    }

    public void setTeams(List<HomeSearchItem> newTeams) {
        teams.clear();
        teams.addAll(newTeams);
        render();
    }

    /** Empties the box and shows the Home sections again. */
    public void clear() {
        input.setText("");
        hideKeyboard();
    }

    public boolean isSearching() {
        return input.getText().toString().trim().length() > 0;
    }

    private List<HomeSearchItem> currentResults() {
        List<HomeSearchItem> all = new ArrayList<>(friends.values());
        all.addAll(teams);
        all.addAll(features);
        return HomeSearch.filter(input.getText().toString(), all, MAX_PER_GROUP);
    }

    private void render() {
        boolean searching = isSearching();
        clearButton.setVisibility(searching ? View.VISIBLE : View.GONE);
        homeSections.setVisibility(searching ? View.GONE : View.VISIBLE);
        results.setVisibility(searching ? View.VISIBLE : View.GONE);
        results.removeAllViews();
        if (!searching) {
            return;
        }

        List<HomeSearchItem> found = currentResults();
        if (found.isEmpty()) {
            TextView empty = text("No matches. Press Enter to search players.", 14,
                    R.color.gtf_text_muted, false);
            empty.setPadding(0, dp(12), 0, dp(12));
            results.addView(empty);
            return;
        }

        HomeSearchItem.Type lastType = null;
        for (HomeSearchItem item : found) {
            if (item.type() != lastType) {
                results.addView(groupHeader(item.type(), lastType == null));
                lastType = item.type();
            }
            results.addView(row(item));
        }
    }

    private View groupHeader(HomeSearchItem.Type type, boolean first) {
        String label;
        switch (type) {
            case FRIEND:
                label = "Friends";
                break;
            case TEAM:
                label = "Teams";
                break;
            default:
                label = "Features";
                break;
        }
        TextView header = text(label, 12, R.color.gtf_text_muted, true);
        header.setAllCaps(true);
        header.setPadding(0, dp(first ? 8 : 16), 0, dp(4));
        return header;
    }

    private View row(HomeSearchItem item) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        row.setBackgroundResource(android.R.drawable.list_selector_background);

        if (item.type() == HomeSearchItem.Type.FRIEND) {
            TextView avatar = text(HomeCardText.initials(item.title()), 14, R.color.gtf_text, true);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackgroundResource(R.drawable.bg_circle_surface_alt);
            row.addView(avatar, new LinearLayout.LayoutParams(dp(36), dp(36)));
        } else {
            ImageView icon = new ImageView(activity);
            icon.setImageResource(item.type() == HomeSearchItem.Type.TEAM
                    ? R.drawable.ic_friends
                    : HomeFeatureLauncher.iconFor(item.feature()));
            icon.setColorFilter(ContextCompat.getColor(activity, R.color.gtf_primary));
            icon.setBackgroundResource(R.drawable.bg_circle_primary_soft);
            icon.setPadding(dp(8), dp(8), dp(8), dp(8));
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(36)));
        }

        LinearLayout texts = new LinearLayout(activity);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginStart(dp(12));
        texts.addView(text(item.title(), 14, R.color.gtf_text, true));
        if (!item.subtitle().isEmpty()) {
            texts.addView(text(item.subtitle(), 12, R.color.gtf_text_muted, false));
        }
        row.addView(texts, textParams);

        row.setOnClickListener(v -> open(item));
        return row;
    }

    private TextView text(String value, int sizeSp, int colorRes, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setTextColor(ContextCompat.getColor(activity, colorRes));
        if (bold) {
            view.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        return view;
    }

    /** Enter opens the best match, or Players / Teams when nothing matches. */
    private void openFirstResult() {
        List<HomeSearchItem> found = currentResults();
        if (found.isEmpty()) {
            hideKeyboard();
            HomeFeatureLauncher.open(activity, HomeFeature.FIND_PLAYERS);
        } else {
            open(found.get(0));
        }
    }

    private void open(HomeSearchItem item) {
        hideKeyboard();
        switch (item.type()) {
            case FRIEND: {
                Intent intent = new Intent(activity, PlayerDetailActivity.class);
                intent.putExtra("PLAYER_UID", item.id());
                intent.putExtra("FROM_FRIENDS", true);
                activity.startActivity(intent);
                break;
            }
            case TEAM: {
                Intent intent = new Intent(activity, TeamDetailsActivity.class);
                intent.putExtra("TEAM_ID", item.id());
                activity.startActivity(intent);
                break;
            }
            default:
                HomeFeatureLauncher.open(activity, item.feature());
                break;
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm =
                (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        }
        input.clearFocus();
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
