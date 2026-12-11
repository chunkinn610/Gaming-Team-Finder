package com.example.gamingteamfinder.messages.team.group;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Keeps one {@link TeamGroupUnreadWatcher} per team the player is in.
 * Call {@link #sync} whenever the list of teams changes.
 */
public final class TeamGroupWatchers {

    public interface Listener {
        void onChanged();
    }

    private final FirebaseFirestore db;
    private final Listener listener;
    private final Map<String, TeamGroupUnreadWatcher> watchers = new HashMap<>();
    @Nullable private String uid;

    public TeamGroupWatchers(@NonNull FirebaseFirestore db, @NonNull Listener listener) {
        this.db = db;
        this.listener = listener;
    }

    /** Starts watchers for new teams and stops the ones for teams left. */
    public void sync(@NonNull String uid, @NonNull Collection<String> teamIds) {
        if (!uid.equals(this.uid)) {
            stop();
            this.uid = uid;
        }

        boolean removed = false;
        Iterator<Map.Entry<String, TeamGroupUnreadWatcher>> it = watchers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, TeamGroupUnreadWatcher> entry = it.next();
            if (!teamIds.contains(entry.getKey())) {
                entry.getValue().stop();
                it.remove();
                removed = true;
            }
        }

        for (String teamId : teamIds) {
            if (!watchers.containsKey(teamId)) {
                watchers.put(teamId, new TeamGroupUnreadWatcher(
                        db, teamId, uid, w -> listener.onChanged()));
            }
        }

        if (removed) {
            listener.onChanged();
        }
    }

    @Nullable
    public TeamGroupUnreadWatcher get(@NonNull String teamId) {
        return watchers.get(teamId);
    }

    public long unread(@NonNull String teamId) {
        TeamGroupUnreadWatcher watcher = watchers.get(teamId);
        return watcher == null ? 0 : watcher.unread();
    }

    public long totalUnread() {
        long total = 0;
        for (TeamGroupUnreadWatcher watcher : watchers.values()) {
            total += watcher.unread();
        }
        return total;
    }

    public void stop() {
        for (TeamGroupUnreadWatcher watcher : new ArrayList<>(watchers.values())) {
            watcher.stop();
        }
        watchers.clear();
        uid = null;
    }
}
