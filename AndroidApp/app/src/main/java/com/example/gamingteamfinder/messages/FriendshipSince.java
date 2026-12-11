package com.example.gamingteamfinder.messages;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.gamingteamfinder.friends.FriendRequestHelper;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Date;

/**
 * When two players became friends (friends/{id}.createdAt).
 *
 * Old messages stay in Firestore, but after two players remove each
 * other and become friends again, the app only shows messages sent
 * after the newest friendship started, so the chat starts fresh.
 */
public final class FriendshipSince {

    public interface Callback {
        // since is null when there is no friendship or no start time
        void onLoaded(@Nullable Timestamp since);
    }

    private FriendshipSince() {
    }

    public static void load(
            @NonNull FirebaseFirestore db,
            @NonNull String uidA,
            @NonNull String uidB,
            @NonNull Callback callback
    ) {

        db.collection("friends")
                .document(FriendRequestHelper.friendId(uidA, uidB))
                .get()
                .addOnSuccessListener(document ->
                        callback.onLoaded(
                                document.exists()
                                        ? document.getTimestamp("createdAt")
                                        : null
                        )
                )
                .addOnFailureListener(e -> callback.onLoaded(null));
    }

    // True when something happened before the current friendship started,
    // so it belongs to an earlier friendship and is hidden.
    // A missing time (for example a message still being sent) is never hidden.
    public static boolean isBeforeFriendship(@Nullable Date time, @Nullable Date since) {
        return time != null && since != null && time.before(since);
    }

    public static boolean isBeforeFriendship(@Nullable Timestamp time, @Nullable Timestamp since) {
        return isBeforeFriendship(
                time == null ? null : time.toDate(),
                since == null ? null : since.toDate()
        );
    }
}
