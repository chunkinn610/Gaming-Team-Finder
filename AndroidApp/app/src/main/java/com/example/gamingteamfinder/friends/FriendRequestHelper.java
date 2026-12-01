package com.example.gamingteamfinder.friends;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Checks the friend request status between two players.
 *
 * Document IDs used by the app:
 *  - playerRequests/{fromUid}_{toUid}
 *  - friends/{smallerUid}_{biggerUid}
 */
public final class FriendRequestHelper {

    public interface StatusCallback {

        /**
         * @param status            relationship between the two players
         * @param incomingRequestId ID of the other player's pending request,
         *                          only set when status is REQUEST_RECEIVED
         */
        void onStatus(
                @NonNull FriendRequestStatus status,
                @Nullable String incomingRequestId
        );
    }

    private FriendRequestHelper() {
    }

    public static String requestId(String fromUid, String toUid) {
        return fromUid + "_" + toUid;
    }

    public static String friendId(String uidA, String uidB) {

        if (uidA.compareTo(uidB) < 0) {
            return uidA + "_" + uidB;
        }

        return uidB + "_" + uidA;
    }

    public static void checkStatus(
            @NonNull FirebaseFirestore db,
            @NonNull String currentUid,
            @NonNull String otherUid,
            @NonNull StatusCallback callback
    ) {

        if (currentUid.equals(otherUid)) {
            callback.onStatus(FriendRequestStatus.SELF, null);
            return;
        }

        String outgoingId = requestId(currentUid, otherUid);
        String incomingId = requestId(otherUid, currentUid);

        Task<DocumentSnapshot> friendTask = db.collection("friends")
                .document(friendId(currentUid, otherUid))
                .get();

        Task<DocumentSnapshot> outgoingTask = db.collection("playerRequests")
                .document(outgoingId)
                .get();

        Task<DocumentSnapshot> incomingTask = db.collection("playerRequests")
                .document(incomingId)
                .get();

        Tasks.whenAllComplete(friendTask, outgoingTask, incomingTask)
                .addOnCompleteListener(done -> {

                    if (!friendTask.isSuccessful()
                            || !outgoingTask.isSuccessful()
                            || !incomingTask.isSuccessful()) {

                        callback.onStatus(FriendRequestStatus.UNKNOWN, null);
                        return;
                    }

                    if (friendTask.getResult().exists()) {
                        callback.onStatus(FriendRequestStatus.FRIENDS, null);
                        return;
                    }

                    if (isPending(incomingTask.getResult())) {
                        callback.onStatus(
                                FriendRequestStatus.REQUEST_RECEIVED,
                                incomingId
                        );
                        return;
                    }

                    if (isPending(outgoingTask.getResult())) {
                        callback.onStatus(FriendRequestStatus.REQUEST_SENT, null);
                        return;
                    }

                    callback.onStatus(FriendRequestStatus.CAN_SEND, null);
                });
    }

    private static boolean isPending(DocumentSnapshot request) {
        return request.exists()
                && "pending".equals(request.getString("status"));
    }
}
