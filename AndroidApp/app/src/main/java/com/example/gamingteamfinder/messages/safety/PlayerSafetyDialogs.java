package com.example.gamingteamfinder.messages.safety;

import android.app.Activity;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Confirmation dialogs for blocking and unblocking a player.
 * Used by the player profile, the chat screen and the block list.
 */
public final class PlayerSafetyDialogs {

    private PlayerSafetyDialogs() {
    }

    public static void confirmBlock(
            @NonNull Activity activity,
            @NonNull String playerUid,
            @Nullable String playerName,
            @NonNull Runnable onBlocked
    ) {

        String name = displayName(playerName);

        new AlertDialog.Builder(activity)
                .setTitle("Block " + name + "?")
                .setMessage(
                        "You will not be able to message each other "
                                + "or send each other friend requests. "
                                + "If you are friends, you stay friends and can chat "
                                + "again after you unblock them in Settings."
                )
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Block", (dialog, which) -> {

                    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

                    if (user == null) {
                        toast(activity, "Please log in first.");
                        return;
                    }

                    BlockRepository.block(
                            FirebaseFirestore.getInstance(),
                            user.getUid(),
                            playerUid,
                            name,
                            new BlockRepository.ResultCallback() {
                                @Override
                                public void onSuccess() {
                                    toast(activity, name + " has been blocked.");
                                    onBlocked.run();
                                }

                                @Override
                                public void onFailure(@NonNull Exception e) {
                                    toast(activity, "Could not block this player. Please try again.");
                                }
                            }
                    );
                })
                .show();
    }

    public static void confirmUnblock(
            @NonNull Activity activity,
            @NonNull String playerUid,
            @Nullable String playerName,
            @NonNull Runnable onUnblocked
    ) {

        String name = displayName(playerName);

        new AlertDialog.Builder(activity)
                .setTitle("Unblock " + name + "?")
                .setMessage(
                        "If you are friends, you can chat again right away. "
                                + "Otherwise, you can send each other friend requests again."
                )
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Unblock", (dialog, which) -> {

                    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

                    if (user == null) {
                        toast(activity, "Please log in first.");
                        return;
                    }

                    BlockRepository.unblock(
                            FirebaseFirestore.getInstance(),
                            user.getUid(),
                            playerUid,
                            new BlockRepository.ResultCallback() {
                                @Override
                                public void onSuccess() {
                                    toast(activity, name + " has been unblocked.");
                                    onUnblocked.run();
                                }

                                @Override
                                public void onFailure(@NonNull Exception e) {
                                    toast(activity, "Could not unblock this player. Please try again.");
                                }
                            }
                    );
                })
                .show();
    }

    private static String displayName(@Nullable String name) {
        return name == null || name.trim().isEmpty() ? "this player" : name;
    }

    private static void toast(Activity activity, String message) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
