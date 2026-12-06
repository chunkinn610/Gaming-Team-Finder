package com.example.gamingteamfinder.messages.team.group;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.messages.team.TeamChatMessage;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Follows one team group chat for a player: unread count and last message.
 * Used by Messages > Teams, the Team Details icon and Home.
 */
public final class TeamGroupUnreadWatcher {

    public interface Listener {
        void onChanged(@NonNull TeamGroupUnreadWatcher watcher);
    }

    @NonNull public final String teamId;
    private final String uid;
    private final Listener listener;

    private ListenerRegistration messagesRegistration;
    private ListenerRegistration readRegistration;

    private List<TeamChatMessage> messages = new ArrayList<>();
    @Nullable private Date lastReadAt;
    private boolean messagesLoaded = false;
    private boolean readLoaded = false;

    public TeamGroupUnreadWatcher(
            @NonNull FirebaseFirestore db,
            @NonNull String teamId,
            @NonNull String uid,
            @NonNull Listener listener
    ) {
        this.teamId = teamId;
        this.uid = uid;
        this.listener = listener;

        messagesRegistration = TeamGroupChatRepository.listenRecentMessages(db, teamId, list -> {
            messages = list;
            messagesLoaded = true;
            notifyIfReady();
        });

        readRegistration = TeamGroupChatRepository.listenLastRead(db, teamId, uid, time -> {
            lastReadAt = time;
            readLoaded = true;
            notifyIfReady();
        });
    }

    private void notifyIfReady() {
        if (messagesLoaded && readLoaded) {
            listener.onChanged(this);
        }
    }

    public long unread() {
        return GroupUnread.count(messages, uid, lastReadAt);
    }

    @Nullable
    public TeamChatMessage lastMessage() {
        return GroupUnread.latest(messages);
    }

    public void stop() {
        if (messagesRegistration != null) {
            messagesRegistration.remove();
            messagesRegistration = null;
        }
        if (readRegistration != null) {
            readRegistration.remove();
            readRegistration = null;
        }
    }
}
