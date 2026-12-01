package com.example.gamingteamfinder.messages.safety;

import androidx.annotation.NonNull;

/**
 * One row of the signed-in user's block list.
 */
public final class BlockedPlayer {

    @NonNull
    public final String uid;

    @NonNull
    public final String name;

    public BlockedPlayer(@NonNull String uid, @NonNull String name) {
        this.uid = uid;
        this.name = name;
    }
}
