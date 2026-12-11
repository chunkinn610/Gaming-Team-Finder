package com.example.gamingteamfinder.teams

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Firestore writes for leaving a team, removing a member and deleting a team.
 * The matching security rules are in firestore.rules (teams section).
 */
object TeamMembershipRepository {

    private const val TAG = "TeamMembership"

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    /**
     * Takes one player out of a team: removes them from memberIds, lowers
     * currentPlayers, deletes their member document and their old join
     * request (so they can ask to join again later).
     * Used both when a player leaves and when the owner removes a player.
     */
    @JvmStatic
    fun removeMember(teamId: String, memberUid: String): Task<Void?> {
        val teamRef = db.collection("teams").document(teamId)
        val memberRef = teamRef.collection("members").document(memberUid)
        val requestRef = teamRef.collection("joinRequests").document(memberUid)

        return db.runTransaction<Void?> { transaction ->
            val team = transaction.get(teamRef)
            val request = transaction.get(requestRef)

            val memberIds = team.get("memberIds") as? List<*> ?: emptyList<Any>()
            if (!team.exists() || memberUid !in memberIds) {
                throw IllegalStateException("This player is not in the team")
            }
            if (team.getString("ownerId") == memberUid) {
                throw IllegalStateException("The owner cannot leave. Delete the team instead.")
            }

            transaction.update(
                teamRef,
                mapOf(
                    "memberIds" to FieldValue.arrayRemove(memberUid),
                    "currentPlayers" to FieldValue.increment(-1)
                )
            )
            transaction.delete(memberRef)
            if (request.exists()) {
                transaction.delete(requestRef)
            }
            null
        }
    }

    /**
     * Deletes a team with its group chat, member documents and join requests.
     * Only the owner may do this.
     *
     * The group chat goes first, while the team still exists, because the
     * rules check that the caller owns the team. If the chat cannot be
     * deleted (for example the G5-G7 rules are not deployed yet) the team is
     * still deleted, as before, and the chat stays behind.
     */
    @JvmStatic
    fun deleteTeam(teamId: String): Task<Void?> {
        return TeamGroupChatCleanup.deleteAll(db, teamId)
            .continueWithTask<Void?> { cleanup ->
                if (!cleanup.isSuccessful) {
                    Log.w(TAG, "Team group chat was not deleted", cleanup.exception)
                }
                deleteTeamDocuments(teamId)
            }
    }

    private fun deleteTeamDocuments(teamId: String): Task<Void?> {
        val teamRef = db.collection("teams").document(teamId)
        val membersTask = teamRef.collection("members").get()
        val requestsTask = teamRef.collection("joinRequests").get()

        return Tasks.whenAllSuccess<Any>(membersTask, requestsTask)
            .continueWithTask { task ->
                if (!task.isSuccessful) {
                    throw task.exception ?: IllegalStateException("Could not load team data")
                }
                val batch = db.batch()
                membersTask.result.documents.forEach { batch.delete(it.reference) }
                requestsTask.result.documents.forEach { batch.delete(it.reference) }
                batch.delete(teamRef)
                batch.commit()
            }
    }
}
