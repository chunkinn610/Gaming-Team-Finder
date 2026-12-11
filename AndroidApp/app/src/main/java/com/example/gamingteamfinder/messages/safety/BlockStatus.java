package com.example.gamingteamfinder.messages.safety;

/**
 * Block state between the signed-in user and another player.
 */
public enum BlockStatus {

    // Neither player has blocked the other
    NONE,

    // The signed-in user blocked the other player
    BLOCKED_BY_ME,

    // The other player blocked the signed-in user
    BLOCKED_ME,

    // The status could not be checked (network or permission error)
    UNKNOWN
}
