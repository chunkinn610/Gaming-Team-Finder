package com.example.gamingteamfinder.home;

/**
 * App features that Home can open from search results and Quick Actions.
 * Plain values only (no Android classes), so it can be unit tested.
 * The order here is the default Quick Actions order for a new player.
 */
public enum HomeFeature {
    FIND_PLAYERS("Players / Teams", "Find teammates", "players teams search find teammates browse", true),
    CREATE_TEAM("Create Team", "Start a squad", "team squad new create", true),
    MESSAGES("Messages", "Chat with friends", "chat inbox dm conversation", true),
    LFG("Looking for Group", "Join a group now", "lfg group party post queue", true),
    FRIENDS("Friends", "Your friends list", "friend requests buddies", true),
    NOTIFICATIONS("Notifications", "Requests and updates", "alerts requests invites", true),
    PROFILE("My Profile", "See your profile", "me profile riot rank", true),
    SETTINGS("Settings", "Display, account and more", "display dark light mode theme options account", true),
    EDIT_PROFILE("Edit Profile", "Change your Riot ID, rank and role", "riot id rank role about region", false),
    BLOCKED_PLAYERS("Blocked Players", "Players you blocked", "block blocked safety", false);

    private final String title;
    private final String subtitle;
    private final String keywords;
    private final boolean quickAction;

    HomeFeature(String title, String subtitle, String keywords, boolean quickAction) {
        this.title = title;
        this.subtitle = subtitle;
        this.keywords = keywords;
        this.quickAction = quickAction;
    }

    public String title() {
        return title;
    }

    public String subtitle() {
        return subtitle;
    }

    public String keywords() {
        return keywords;
    }

    /** True when this feature may appear as a Quick Actions tile. */
    public boolean isQuickAction() {
        return quickAction;
    }
}
