package com.example.gamingteamfinder.home;

/** One thing the Home search can find: a friend, a team or an app feature. */
public final class HomeSearchItem {

    /** Results are shown in this order: friends, then teams, then features. */
    public enum Type { FRIEND, TEAM, FEATURE }

    private final Type type;
    private final String id;
    private final String title;
    private final String subtitle;
    private final String keywords;
    private final HomeFeature feature;

    private HomeSearchItem(Type type, String id, String title, String subtitle,
                           String keywords, HomeFeature feature) {
        this.type = type;
        this.id = id;
        this.title = title == null ? "" : title;
        this.subtitle = subtitle == null ? "" : subtitle;
        this.keywords = keywords == null ? "" : keywords;
        this.feature = feature;
    }

    public static HomeSearchItem friend(String uid, String name, String details) {
        return new HomeSearchItem(Type.FRIEND, uid, name, details, "", null);
    }

    public static HomeSearchItem team(String teamId, String teamName) {
        return new HomeSearchItem(Type.TEAM, teamId, teamName, "Team", "", null);
    }

    public static HomeSearchItem feature(HomeFeature feature) {
        return new HomeSearchItem(Type.FEATURE, feature.name(), feature.title(),
                feature.subtitle(), feature.keywords(), feature);
    }

    public Type type() {
        return type;
    }

    /** Friend uid, team id, or the feature name. */
    public String id() {
        return id;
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

    /** The feature to open, or null for friends and teams. */
    public HomeFeature feature() {
        return feature;
    }
}
