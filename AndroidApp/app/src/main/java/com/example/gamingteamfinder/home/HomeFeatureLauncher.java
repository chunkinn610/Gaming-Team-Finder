package com.example.gamingteamfinder.home;

import android.app.Activity;
import android.content.Intent;

import com.example.gamingteamfinder.EditProfileActivity;
import com.example.gamingteamfinder.FriendsActivity;
import com.example.gamingteamfinder.MessagesActivity;
import com.example.gamingteamfinder.ProfileActivity;
import com.example.gamingteamfinder.R;
import com.example.gamingteamfinder.SearchPlayerActivity;
import com.example.gamingteamfinder.SettingsActivity;
import com.example.gamingteamfinder.createTeam.CreateTeamActivity;
import com.example.gamingteamfinder.messages.safety.BlockedPlayersActivity;
import com.example.gamingteamfinder.notifications.NotificationsActivity;
import com.example.gamingteamfinder.teams.lfg.LfgActivity;

/** Opens a HomeFeature (and counts it for Quick Actions) and gives its icon. */
public final class HomeFeatureLauncher {

    private HomeFeatureLauncher() {
    }

    public static void open(Activity activity, HomeFeature feature) {
        QuickActionUsageStore.record(activity, feature);
        activity.startActivity(new Intent(activity, screenFor(feature)));
    }

    private static Class<?> screenFor(HomeFeature feature) {
        switch (feature) {
            case CREATE_TEAM:
                return CreateTeamActivity.class;
            case MESSAGES:
                return MessagesActivity.class;
            case LFG:
                return LfgActivity.class;
            case FRIENDS:
                return FriendsActivity.class;
            case NOTIFICATIONS:
                return NotificationsActivity.class;
            case PROFILE:
                return ProfileActivity.class;
            case SETTINGS:
                return SettingsActivity.class;
            case EDIT_PROFILE:
                return EditProfileActivity.class;
            case BLOCKED_PLAYERS:
                return BlockedPlayersActivity.class;
            case FIND_PLAYERS:
            default:
                return SearchPlayerActivity.class;
        }
    }

    public static int iconFor(HomeFeature feature) {
        switch (feature) {
            case CREATE_TEAM:
                return R.drawable.ic_add;
            case MESSAGES:
                return R.drawable.ic_nav_messages;
            case LFG:
                return R.drawable.ic_nav_lfg;
            case FRIENDS:
                return R.drawable.ic_friends;
            case NOTIFICATIONS:
                return R.drawable.ic_notification;
            case PROFILE:
            case EDIT_PROFILE:
                return R.drawable.ic_nav_profile;
            case SETTINGS:
                return R.drawable.ic_settings_display;
            case BLOCKED_PLAYERS:
                return R.drawable.ic_block;
            case FIND_PLAYERS:
            default:
                return R.drawable.ic_nav_search;
        }
    }
}
