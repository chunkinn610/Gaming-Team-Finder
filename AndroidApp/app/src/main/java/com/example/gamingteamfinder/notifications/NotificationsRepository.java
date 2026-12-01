package com.example.gamingteamfinder.notifications;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.Map;

/**
 * All Firestore reads and writes used by the Notifications feature.
 * Keeps the screen and the Home badge free of query details.
 */
public class NotificationsRepository {

    public static final String STATUS_PENDING = "pending";

    private final FirebaseFirestore db;

    public NotificationsRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    /** Pending friend requests sent to this user, updated in real time. */
    public ListenerRegistration listenFriendRequests(
            @NonNull String uid,
            @NonNull EventListener<QuerySnapshot> listener
    ) {
        return db.collection("playerRequests")
                .whereEqualTo("toUid", uid)
                .whereEqualTo("status", STATUS_PENDING)
                .addSnapshotListener(listener);
    }

    /** Pending join requests for teams this user owns, updated in real time. */
    public ListenerRegistration listenTeamJoinRequests(
            @NonNull String uid,
            @NonNull EventListener<QuerySnapshot> listener
    ) {
        return db.collectionGroup("joinRequests")
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("status", STATUS_PENDING)
                .addSnapshotListener(listener);
    }

    public Task<DocumentSnapshot> getUser(@NonNull String uid) {
        return db.collection("users").document(uid).get();
    }

    public Task<DocumentSnapshot> getTeam(@NonNull String teamId) {
        return db.collection("teams").document(teamId).get();
    }

    public Task<Void> declineFriendRequest(@NonNull String requestId) {
        return db.collection("playerRequests")
                .document(requestId)
                .update("status", "declined");
    }

    /**
     * Accepts or denies a team join request in one transaction.
     * Accepting adds the player to the team's members and memberIds.
     */
    public Task<Void> respondToTeamJoinRequest(
            @NonNull String ownerUid,
            @NonNull DocumentReference requestRef,
            @NonNull String teamId,
            @NonNull String requesterId,
            boolean accept
    ) {
        DocumentReference teamRef =
                db.collection("teams").document(teamId);

        DocumentReference memberRef =
                teamRef.collection("members").document(requesterId);

        return db.runTransaction(transaction -> {

            DocumentSnapshot team = transaction.get(teamRef);
            DocumentSnapshot request = transaction.get(requestRef);
            DocumentSnapshot member = transaction.get(memberRef);

            if (!team.exists() || !request.exists()) {
                throw new FirebaseFirestoreException(
                        "Team or request not found",
                        FirebaseFirestoreException.Code.NOT_FOUND
                );
            }

            if (!ownerUid.equals(team.getString("ownerId"))
                    || !ownerUid.equals(request.getString("ownerId"))
                    || !teamId.equals(request.getString("teamId"))
                    || !requesterId.equals(request.getString("requesterId"))) {
                throw new FirebaseFirestoreException(
                        "Not authorized",
                        FirebaseFirestoreException.Code.PERMISSION_DENIED
                );
            }

            if (!STATUS_PENDING.equals(request.getString("status"))) {
                throw new FirebaseFirestoreException(
                        "Request already processed",
                        FirebaseFirestoreException.Code.ABORTED
                );
            }

            if (!accept) {
                transaction.update(requestRef, "status", "denied");
                return null;
            }

            Long current = team.getLong("currentPlayers");
            Long maximum = team.getLong("maxPlayers");

            long currentCount = current == null ? 1 : current;
            long maxCount = maximum == null ? 5 : maximum;

            if (currentCount >= maxCount) {
                throw new FirebaseFirestoreException(
                        "Team is full",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION
                );
            }

            if (member.exists()) {
                throw new FirebaseFirestoreException(
                        "Player is already a member",
                        FirebaseFirestoreException.Code.ALREADY_EXISTS
                );
            }

            Map<String, Object> memberData = new HashMap<>();
            memberData.put("userId", requesterId);
            memberData.put("role", "member");
            memberData.put("joinedAt", FieldValue.serverTimestamp());

            transaction.set(memberRef, memberData);

            transaction.update(
                    teamRef,
                    "memberIds", FieldValue.arrayUnion(requesterId),
                    "currentPlayers", FieldValue.increment(1)
            );

            transaction.update(requestRef, "status", "accepted");

            return null;
        });
    }

    /** Best display name for a user doc, falling back when no profile exists. */
    public static String displayNameOf(DocumentSnapshot userDoc) {
        if (userDoc == null || !userDoc.exists()) {
            return "Unknown player";
        }

        String name = userDoc.getString("displayName");

        if (name == null || name.trim().isEmpty()) {
            name = userDoc.getString("username");
        }

        if (name == null || name.trim().isEmpty()) {
            return "Player";
        }

        return name;
    }

    /** Returns the value, or "Not set" when it is empty. */
    public static String valueOrNotSet(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "Not set";
        }
        return value;
    }
}
