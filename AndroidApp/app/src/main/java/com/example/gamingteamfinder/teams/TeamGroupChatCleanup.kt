package com.example.gamingteamfinder.teams

import com.example.gamingteamfinder.messages.team.group.TeamGroupChatRepository
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Deletes a team's group chat: teamGroupChats/{teamId}/messages/ and reads/.
 * Called by the owner while the team still exists, right before the team
 * itself is deleted (the rules check ownership through the team document).
 *
 * NEEDS FIRESTORE RULES G5-G7 (owner may delete messages, list and delete
 * reads). Until they are deployed these deletes are refused, and the caller
 * goes on deleting the team as before, so nothing breaks.
 */
object TeamGroupChatCleanup {

    /** Firestore allows 500 writes per batch; stay well under it. */
    const val BATCH_SIZE = 400

    @JvmStatic
    fun deleteAll(db: FirebaseFirestore, teamId: String): Task<Void?> {
        val chatRef = db.collection(TeamGroupChatRepository.COLLECTION).document(teamId)
        val messagesTask = chatRef.collection(TeamGroupChatRepository.MESSAGES).get()
        val readsTask = chatRef.collection(TeamGroupChatRepository.READS).get()

        return Tasks.whenAllComplete(messagesTask, readsTask)
            .continueWithTask<Void?> {
                val refs = mutableListOf<DocumentReference>()
                if (messagesTask.isSuccessful) {
                    messagesTask.result.documents.forEach { refs += it.reference }
                }
                if (readsTask.isSuccessful) {
                    readsTask.result.documents.forEach { refs += it.reference }
                }

                val commits = refs.chunked(BATCH_SIZE).map { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it) }
                    batch.commit()
                }

                val loadError = messagesTask.exception ?: readsTask.exception
                Tasks.whenAll(commits).continueWith<Void?> { commitTask ->
                    val error = commitTask.exception ?: loadError
                    if (error != null) {
                        throw error
                    }
                    null
                }
            }
    }
}
