package com.example.gamingteamfinder.friends;

/**
 * Relationship between the signed-in user and another player,
 * used to decide what the friend request button shows.
 */
public enum FriendRequestStatus {

    // The profile belongs to the signed-in user
    SELF,

    // The two players are already friends
    FRIENDS,

    // The signed-in user sent a request that is still pending
    REQUEST_SENT,

    // The other player sent a request that is still pending
    REQUEST_RECEIVED,

    // No pending request and not friends: a request can be sent
    CAN_SEND,

    // The status could not be checked (network or permission error)
    UNKNOWN
}
