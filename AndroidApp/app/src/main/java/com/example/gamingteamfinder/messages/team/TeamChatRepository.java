package com.example.gamingteamfinder.messages.team;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes "Message owner" chats.
 *
 * teamChats/{teamId}_{askerUid}
 *   teamId, teamName, ownerUid, askerUid, askerName,
 *   ownerUnreadCount, askerUnreadCount, askerStreak,
 *   lastMessage, lastMessageId, lastSenderUid,
 *   ownerLastReadAt, askerLastReadAt, createdAt, updatedAt
 * teamChats/{id}/messages/{messageId}
 *   senderUid, text, createdAt
 *
 * Each message is written in one batch with the chat summary, which the
 * Firestore rules require (that is how the 3-message limit is enforced).
 */
public final class TeamChatRepository {

    public static final String COLLECTION = "teamChats";
    public static final String MESSAGES = "messages";

    public interface ChatsListener {
        void onChats(@NonNull List<TeamChat> chats);
    }

    public interface ChatListener {
        void onChat(@Nullable TeamChat chat);
    }

    public interface MessagesListener {
        void onMessages(@NonNull List<TeamChatMessage> messages);
    }

    public interface ResultCallback {
        void onSuccess();

        void onFailure(@NonNull Exception e);
    }

    private TeamChatRepository() {
    }

    private static DocumentReference chatRef(FirebaseFirestore db, String chatId) {
        return db.collection(COLLECTION).document(chatId);
    }

    @Nullable
    public static TeamChat toChat(@NonNull DocumentSnapshot document) {
        if (!document.exists()) {
            return null;
        }
        Map<String, Object> fields = new HashMap<>();
        Map<String, Object> data = document.getData();
        if (data != null) {
            fields.putAll(data);
        }
        // Timestamps to plain dates for TeamChat.fromFields
        com.google.firebase.Timestamp updated = document.getTimestamp("updatedAt");
        fields.put("updatedAt", updated == null ? null : updated.toDate());
        for (String field : new String[]{"askerDeletedAt", "ownerDeletedAt"}) {
            com.google.firebase.Timestamp time = document.getTimestamp(
                    field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
            fields.put(field, time == null ? null : time.toDate());
        }
        return TeamChat.fromFields(document.getId(), fields);
    }

    public static ListenerRegistration listenChat(
            @NonNull FirebaseFirestore db,
            @NonNull String chatId,
            @NonNull ChatListener listener
    ) {
        return chatRef(db, chatId).addSnapshotListener((snapshot, error) ->
                listener.onChat(error != null || snapshot == null ? null : toChat(snapshot))
        );
    }

    /** Chats the player started as the asker (Messages > Teams). */
    public static ListenerRegistration listenAskerChats(
            @NonNull FirebaseFirestore db,
            @NonNull String askerUid,
            @NonNull ChatsListener listener
    ) {
        return db.collection(COLLECTION)
                .whereEqualTo("askerUid", askerUid)
                .addSnapshotListener((snapshot, error) ->
                        listener.onChats(error != null || snapshot == null
                                ? new ArrayList<>()
                                : sorted(snapshot.getDocuments()))
                );
    }

    /** Chats sent to all teams the player owns (unread counts). */
    public static ListenerRegistration listenOwnerChats(
            @NonNull FirebaseFirestore db,
            @NonNull String ownerUid,
            @NonNull ChatsListener listener
    ) {
        return db.collection(COLLECTION)
                .whereEqualTo("ownerUid", ownerUid)
                .addSnapshotListener((snapshot, error) ->
                        listener.onChats(error != null || snapshot == null
                                ? new ArrayList<>()
                                : sorted(snapshot.getDocuments()))
                );
    }

    public static ListenerRegistration listenMessages(
            @NonNull FirebaseFirestore db,
            @NonNull String chatId,
            @NonNull MessagesListener listener
    ) {
        return chatRef(db, chatId)
                .collection(MESSAGES)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    List<TeamChatMessage> messages = new ArrayList<>();
                    if (error == null && snapshot != null) {
                        for (DocumentSnapshot document : snapshot.getDocuments()) {
                            com.google.firebase.Timestamp created = document.getTimestamp("createdAt");
                            messages.add(new TeamChatMessage(
                                    document.getId(),
                                    document.getString("senderUid"),
                                    document.getString("text"),
                                    created == null ? null : created.toDate()
                            ));
                        }
                    }
                    listener.onMessages(messages);
                });
    }

    /**
     * Sends a message. The asker's first message also creates the chat.
     * current is the chat as last loaded (null when it does not exist yet).
     */
    public static void send(
            @NonNull FirebaseFirestore db,
            @Nullable TeamChat current,
            @NonNull String teamId,
            @NonNull String teamName,
            @NonNull String ownerUid,
            @NonNull String senderUid,
            @NonNull String senderName,
            @NonNull String text,
            @NonNull ResultCallback callback
    ) {

        if (current != null) {
            writeMessage(db, current, senderUid, text, callback);
            return;
        }

        // First message: create the chat (counts start at 0), then send
        String chatId = TeamChat.chatId(teamId, senderUid);

        Map<String, Object> chat = new HashMap<>();
        chat.put("teamId", teamId);
        chat.put("teamName", teamName);
        chat.put("ownerUid", ownerUid);
        chat.put("askerUid", senderUid);
        chat.put("askerName", senderName);
        chat.put("ownerUnreadCount", 0L);
        chat.put("askerUnreadCount", 0L);
        chat.put("askerStreak", 0L);
        chat.put("createdAt", FieldValue.serverTimestamp());
        chat.put("updatedAt", FieldValue.serverTimestamp());

        chatRef(db, chatId).set(chat)
                .addOnSuccessListener(unused -> {
                    TeamChat created = new TeamChat(
                            chatId, teamId, teamName, ownerUid, senderUid, senderName,
                            "", null, null, 0, 0, 0
                    );
                    writeMessage(db, created, senderUid, text, callback);
                })
                .addOnFailureListener(callback::onFailure);
    }

    private static void writeMessage(
            FirebaseFirestore db,
            TeamChat chat,
            String senderUid,
            String text,
            ResultCallback callback
    ) {

        DocumentReference chatReference = chatRef(db, chat.id);
        DocumentReference messageRef = chatReference.collection(MESSAGES).document();

        Map<String, Object> message = new HashMap<>();
        message.put("senderUid", senderUid);
        message.put("text", text);
        message.put("createdAt", FieldValue.serverTimestamp());

        Map<String, Object> summary = new HashMap<>();
        summary.put("lastMessage", text);
        summary.put("lastMessageId", messageRef.getId());
        summary.put("lastSenderUid", senderUid);
        summary.put("updatedAt", FieldValue.serverTimestamp());

        // Exact values, not increments, so the rules can check them
        if (chat.isOwner(senderUid)) {
            summary.put("askerStreak", 0L);
            summary.put("askerUnreadCount", chat.askerUnreadCount + 1);
            summary.put("ownerUnreadCount", 0L);
        } else {
            summary.put("askerStreak", chat.askerStreak + 1);
            summary.put("ownerUnreadCount", chat.ownerUnreadCount + 1);
            summary.put("askerUnreadCount", 0L);
        }

        WriteBatch batch = db.batch();
        batch.set(messageRef, message);
        batch.update(chatReference, summary);
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    /** Sets this player's unread count to 0 (only writes when needed). */
    public static void markRead(
            @NonNull FirebaseFirestore db,
            @NonNull TeamChat chat,
            @NonNull String uid
    ) {

        if (chat.unreadFor(uid) <= 0) {
            return;
        }

        String side = chat.isOwner(uid) ? "owner" : "asker";

        Map<String, Object> updates = new HashMap<>();
        updates.put(side + "UnreadCount", 0L);
        updates.put(side + "LastReadAt", FieldValue.serverTimestamp());

        chatRef(db, chat.id).update(updates);
    }

    /**
     * "Delete chat", only for this player: saves their deletedAt (now) and
     * clears their unread count. The other player still sees every message.
     */
    public static void deleteForMe(
            @NonNull FirebaseFirestore db,
            @NonNull TeamChat chat,
            @NonNull String uid,
            @NonNull ResultCallback callback
    ) {
        String side = chat.isOwner(uid) ? "owner" : "asker";

        Map<String, Object> updates = new HashMap<>();
        updates.put(side + "UnreadCount", 0L);
        updates.put(side + "DeletedAt", FieldValue.serverTimestamp());

        chatRef(db, chat.id).update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    private static List<TeamChat> sorted(List<DocumentSnapshot> documents) {
        List<TeamChat> chats = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            TeamChat chat = toChat(document);
            if (chat != null) {
                chats.add(chat);
            }
        }
        // Newest first; sorted here so no Firestore index is needed
        Collections.sort(chats, (a, b) -> {
            Date da = a.updatedAt;
            Date dbb = b.updatedAt;
            if (da == null && dbb == null) return 0;
            if (da == null) return 1;
            if (dbb == null) return -1;
            return dbb.compareTo(da);
        });
        return chats;
    }
}
