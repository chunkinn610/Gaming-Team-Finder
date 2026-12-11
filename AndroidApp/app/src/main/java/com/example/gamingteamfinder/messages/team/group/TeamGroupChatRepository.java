package com.example.gamingteamfinder.messages.team.group;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.messages.team.TeamChatMessage;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes team group chats (owner and all members).
 *
 * teamGroupChats/{teamId}/messages/{messageId}   senderUid, text, createdAt
 * teamGroupChats/{teamId}/reads/{uid}            lastReadAt
 *
 * The Firestore rules let only players in the team's memberIds read or send.
 */
public final class TeamGroupChatRepository {

    public static final String COLLECTION = "teamGroupChats";
    public static final String MESSAGES = "messages";
    public static final String READS = "reads";

    /** How many recent messages the chat screen and unread counts load. */
    public static final int RECENT_LIMIT = 100;

    public static final int MAX_TEXT_LENGTH = 1000;

    public interface MessagesListener {
        void onMessages(@NonNull List<TeamChatMessage> messages);
    }

    public interface LastReadListener {
        void onLastRead(@Nullable Date lastReadAt);
    }

    public interface ResultCallback {
        void onSuccess();

        void onFailure(@NonNull Exception e);
    }

    private TeamGroupChatRepository() {
    }

    private static CollectionReference messagesRef(FirebaseFirestore db, String teamId) {
        return db.collection(COLLECTION).document(teamId).collection(MESSAGES);
    }

    private static DocumentReference readRef(FirebaseFirestore db, String teamId, String uid) {
        return db.collection(COLLECTION).document(teamId).collection(READS).document(uid);
    }

    /** The most recent messages, oldest first. */
    @NonNull
    public static ListenerRegistration listenRecentMessages(
            @NonNull FirebaseFirestore db,
            @NonNull String teamId,
            @NonNull MessagesListener listener
    ) {
        return messagesRef(db, teamId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(RECENT_LIMIT)
                .addSnapshotListener((snapshot, error) -> {
                    List<TeamChatMessage> messages = new ArrayList<>();
                    if (error == null && snapshot != null) {
                        for (DocumentSnapshot document : snapshot.getDocuments()) {
                            // Pending writes have no server time yet: use "now"
                            Timestamp created = document.getTimestamp(
                                    "createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                            messages.add(new TeamChatMessage(
                                    document.getId(),
                                    document.getString("senderUid"),
                                    document.getString("text"),
                                    created == null ? null : created.toDate()
                            ));
                        }
                    }
                    Collections.reverse(messages);
                    listener.onMessages(messages);
                });
    }

    @NonNull
    public static ListenerRegistration listenLastRead(
            @NonNull FirebaseFirestore db,
            @NonNull String teamId,
            @NonNull String uid,
            @NonNull LastReadListener listener
    ) {
        return readRef(db, teamId, uid).addSnapshotListener((document, error) -> {
            Date lastRead = null;
            if (error == null && document != null && document.exists()) {
                Timestamp time = document.getTimestamp(
                        "lastReadAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                lastRead = time == null ? null : time.toDate();
            }
            listener.onLastRead(lastRead);
        });
    }

    public static void send(
            @NonNull FirebaseFirestore db,
            @NonNull String teamId,
            @NonNull String uid,
            @NonNull String text,
            @NonNull ResultCallback callback
    ) {
        Map<String, Object> message = new HashMap<>();
        message.put("senderUid", uid);
        message.put("text", text);
        message.put("createdAt", FieldValue.serverTimestamp());

        messagesRef(db, teamId).add(message)
                .addOnSuccessListener(ref -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    /** Saves "read up to now" for the signed-in player. */
    public static void markRead(
            @NonNull FirebaseFirestore db,
            @NonNull String teamId,
            @NonNull String uid
    ) {
        Map<String, Object> read = new HashMap<>();
        read.put("lastReadAt", FieldValue.serverTimestamp());
        readRef(db, teamId, uid).set(read);
    }
}
