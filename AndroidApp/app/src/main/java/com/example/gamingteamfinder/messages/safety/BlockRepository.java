package com.example.gamingteamfinder.messages.safety;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.friends.FriendRequestHelper;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads and writes player blocks.
 *
 * Document: blocks/{blockerUid}_{blockedUid}
 *  - blockerUid, blockedUid, blockedName, createdAt
 *
 * Blocking also removes the friendship and declines a pending friend
 * request from the blocked player. Firestore rules stop blocked players
 * from sending friend requests or becoming friends again, and chat is
 * only allowed between friends.
 */
public final class BlockRepository {

    public static final String COLLECTION = "blocks";

    public interface StatusCallback {
        void onStatus(@NonNull BlockStatus status);
    }

    public interface ResultCallback {
        void onSuccess();

        void onFailure(@NonNull Exception e);
    }

    public interface UidsCallback {
        void onLoaded(@NonNull Set<String> blockedUids);
    }

    public interface PlayersCallback {
        void onLoaded(@NonNull List<BlockedPlayer> players);

        void onFailure(@NonNull Exception e);
    }

    private BlockRepository() {
    }

    public static String blockId(String blockerUid, String blockedUid) {
        return blockerUid + "_" + blockedUid;
    }

    public static void checkStatus(
            @NonNull FirebaseFirestore db,
            @NonNull String currentUid,
            @NonNull String otherUid,
            @NonNull StatusCallback callback
    ) {

        if (currentUid.equals(otherUid)) {
            callback.onStatus(BlockStatus.NONE);
            return;
        }

        Task<DocumentSnapshot> mineTask = db.collection(COLLECTION)
                .document(blockId(currentUid, otherUid))
                .get();

        Task<DocumentSnapshot> theirsTask = db.collection(COLLECTION)
                .document(blockId(otherUid, currentUid))
                .get();

        Tasks.whenAllComplete(mineTask, theirsTask)
                .addOnCompleteListener(done -> {

                    if (!mineTask.isSuccessful() || !theirsTask.isSuccessful()) {
                        callback.onStatus(BlockStatus.UNKNOWN);
                        return;
                    }

                    if (mineTask.getResult().exists()) {
                        callback.onStatus(BlockStatus.BLOCKED_BY_ME);
                        return;
                    }

                    if (theirsTask.getResult().exists()) {
                        callback.onStatus(BlockStatus.BLOCKED_ME);
                        return;
                    }

                    callback.onStatus(BlockStatus.NONE);
                });
    }

    public static void block(
            @NonNull FirebaseFirestore db,
            @NonNull String currentUid,
            @NonNull String otherUid,
            @Nullable String otherName,
            @NonNull ResultCallback callback
    ) {

        if (currentUid.equals(otherUid)) {
            callback.onFailure(new IllegalArgumentException("You cannot block yourself."));
            return;
        }

        DocumentReference blockRef = db.collection(COLLECTION)
                .document(blockId(currentUid, otherUid));

        DocumentReference friendRef = db.collection("friends")
                .document(FriendRequestHelper.friendId(currentUid, otherUid));

        DocumentReference incomingRef = db.collection("playerRequests")
                .document(FriendRequestHelper.requestId(otherUid, currentUid));

        db.runTransaction(transaction -> {

            // All reads must happen before any write
            DocumentSnapshot friendDoc = transaction.get(friendRef);
            DocumentSnapshot incomingDoc = transaction.get(incomingRef);

            DocumentReference acceptedRef = null;
            DocumentSnapshot acceptedDoc = null;

            if (friendDoc.exists()) {

                String user1Uid = friendDoc.getString("user1Uid");
                String user2Uid = friendDoc.getString("user2Uid");

                if (user1Uid != null && user2Uid != null) {
                    acceptedRef = db.collection("playerRequests")
                            .document(FriendRequestHelper.requestId(user1Uid, user2Uid));
                    acceptedDoc = transaction.get(acceptedRef);
                }
            }

            // Remove the friendship the same way FriendsActivity does,
            // so the two players could add each other again after an unblock
            if (acceptedDoc != null
                    && acceptedDoc.exists()
                    && "accepted".equals(acceptedDoc.getString("status"))) {
                transaction.delete(acceptedRef);
            }

            if (friendDoc.exists()) {
                transaction.delete(friendRef);
            }

            // Decline a pending friend request from the blocked player
            if (incomingDoc.exists()
                    && "pending".equals(incomingDoc.getString("status"))) {
                transaction.update(incomingRef, "status", "declined");
            }

            Map<String, Object> block = new HashMap<>();
            block.put("blockerUid", currentUid);
            block.put("blockedUid", otherUid);
            block.put("blockedName", otherName == null ? "Player" : otherName);
            block.put("createdAt", FieldValue.serverTimestamp());

            transaction.set(blockRef, block);

            return null;

        }).addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    public static void unblock(
            @NonNull FirebaseFirestore db,
            @NonNull String currentUid,
            @NonNull String otherUid,
            @NonNull ResultCallback callback
    ) {

        db.collection(COLLECTION)
                .document(blockId(currentUid, otherUid))
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    // UIDs the signed-in user has blocked. On error, returns an empty set
    // so screens that only use this for filtering still load.
    public static void loadBlockedUids(
            @NonNull FirebaseFirestore db,
            @NonNull String currentUid,
            @NonNull UidsCallback callback
    ) {

        loadBlockedPlayers(db, currentUid, new PlayersCallback() {
            @Override
            public void onLoaded(@NonNull List<BlockedPlayer> players) {
                Set<String> uids = new HashSet<>();
                for (BlockedPlayer player : players) {
                    uids.add(player.uid);
                }
                callback.onLoaded(uids);
            }

            @Override
            public void onFailure(@NonNull Exception e) {
                callback.onLoaded(new HashSet<>());
            }
        });
    }

    public static void loadBlockedPlayers(
            @NonNull FirebaseFirestore db,
            @NonNull String currentUid,
            @NonNull PlayersCallback callback
    ) {

        db.collection(COLLECTION)
                .whereEqualTo("blockerUid", currentUid)
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<BlockedPlayer> players = new ArrayList<>();

                    for (QueryDocumentSnapshot document : snapshot) {

                        String uid = document.getString("blockedUid");

                        if (uid == null || uid.isEmpty()) {
                            continue;
                        }

                        String name = document.getString("blockedName");

                        players.add(new BlockedPlayer(
                                uid,
                                name == null || name.trim().isEmpty() ? "Player" : name
                        ));
                    }

                    callback.onLoaded(players);
                })
                .addOnFailureListener(callback::onFailure);
    }
}
