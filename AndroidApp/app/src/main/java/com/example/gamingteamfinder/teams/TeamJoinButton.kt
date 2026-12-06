package com.example.gamingteamfinder.teams

import com.example.gamingteamfinder.utils.FriendlyErrors
import android.widget.Button
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Sets up a "Join" button for a team: shows Owner / Joined / Full / Pending
 * when the player cannot send a request, otherwise sends a join request
 * to the team owner. Used by the Teams search list and Team Details.
 */
object TeamJoinButton {

    @JvmStatic
    fun bind(
        button: Button,
        teamId: String,
        ownerId: String?,
        memberIds: List<*>?,
        currentPlayers: Long?,
        maxPlayers: Long?,
        joinLabel: String
    ) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        button.setOnClickListener(null)
        when {
            uid == null -> setState(button, "Sign in to join", false)
            uid == ownerId -> setState(button, "Owner", false)
            memberIds?.contains(uid) == true -> setState(button, "Joined", false)
            currentPlayers != null && maxPlayers != null && currentPlayers >= maxPlayers ->
                setState(button, "Full", false)
            else -> {
                setState(button, joinLabel, true)
                button.setOnClickListener { sendRequest(button, teamId, ownerId) }
                // Each player has at most one request document per team.
                FirebaseFirestore.getInstance()
                    .collection("teams").document(teamId)
                    .collection("joinRequests").document(uid)
                    .get()
                    .addOnSuccessListener { request ->
                        if (request.exists() && request.getString("status") == "pending") {
                            setState(button, "Pending", false)
                        }
                    }
            }
        }
    }

    private fun setState(button: Button, text: String, enabled: Boolean) {
        button.text = text
        button.isEnabled = enabled
    }

    private fun sendRequest(button: Button, teamId: String, ownerId: String?) {
        val context = button.context
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Toast.makeText(context, "Please sign in first", Toast.LENGTH_SHORT).show()
            return
        }
        if (ownerId == null || ownerId == uid) return
        button.isEnabled = false

        val db = FirebaseFirestore.getInstance()
        val requestRef = db.collection("teams").document(teamId)
            .collection("joinRequests").document(uid)

        // A transaction prevents duplicate pending requests from rapid taps.
        db.runTransaction { transaction ->
            val previous = transaction.get(requestRef)
            if (previous.exists() && previous.getString("status") == "pending") {
                false
            } else {
                transaction.set(
                    requestRef,
                    hashMapOf(
                        "teamId" to teamId,
                        "ownerId" to ownerId,
                        "requesterId" to uid,
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }
        }.addOnSuccessListener { created ->
            setState(button, "Pending", false)
            Toast.makeText(
                context,
                if (created) "Join request sent" else "Request already pending",
                Toast.LENGTH_SHORT
            ).show()
        }.addOnFailureListener { e ->
            button.isEnabled = true
            Toast.makeText(context, FriendlyErrors.message("Couldn't send the join request.", e), Toast.LENGTH_LONG).show()
        }
    }
}
