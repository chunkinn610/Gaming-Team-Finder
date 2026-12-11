
package com.example.gamingteamfinder.teamDetails

import com.example.gamingteamfinder.utils.FriendlyErrors
import com.example.gamingteamfinder.navigation.BottomNavBar

import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.graphics.Color
import androidx.appcompat.app.AppCompatActivity
import com.example.gamingteamfinder.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.example.gamingteamfinder.utils.TeamLogoHelper
import com.example.gamingteamfinder.utils.TeamScheduleFormatter
import android.content.Intent
import android.view.View
import com.example.gamingteamfinder.createTeam.EditTeamActivity
import com.example.gamingteamfinder.teams.TeamJoinButton
import com.example.gamingteamfinder.teams.TeamMemberRow
import com.example.gamingteamfinder.teams.TeamChatEntry
import com.example.gamingteamfinder.messages.team.group.TeamGroupChatBadge
import com.example.gamingteamfinder.messages.team.group.TeamGroupUnreadWatcher
import com.example.gamingteamfinder.teams.TeamMembershipRepository
import android.app.AlertDialog


class TeamDetailsActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private var teamListener: ListenerRegistration? = null
    private var membersListener: ListenerRegistration? = null
    private var groupChatBadge: TeamGroupUnreadWatcher? = null

    /** True once the team has been shown, to tell "deleted" from "not found". */
    private var teamLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_team_details)
        BottomNavBar.attach(this, BottomNavBar.Tab.NONE)

        findViewById<View>(R.id.buttonBack).setOnClickListener {
            finish()
        }

        val teamId = intent.getStringExtra("TEAM_ID")

        if (teamId.isNullOrBlank()) {
            Toast.makeText(this, "Team ID missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadTeam(teamId)
        loadMembers(teamId)
    }

    private fun loadTeam(teamId: String) {
        teamListener = db.collection("teams")
            .document(teamId)
            .addSnapshotListener { document, error ->

                if (error != null) {
                    Toast.makeText(
                        this,
                        FriendlyErrors.message("Couldn't load the team.", error),
                        Toast.LENGTH_LONG
                    ).show()
                    return@addSnapshotListener
                }

                if (document == null || !document.exists()) {
                    // Deleted by the owner while open, or never existed:
                    // close the screen so its buttons cannot be used any more.
                    showTeamGone(if (teamLoaded) "This team was deleted." else "Team not found.")
                    return@addSnapshotListener
                }
                teamLoaded = true

                val name = document.getString("teamName") ?: "Unnamed Team"
                val game = document.getString("game") ?: "Unknown"
                val mode = document.getString("gameMode") ?: "Unknown"
                val minRank = document.getString("minRank") ?: ""
                val maxRank = document.getString("maxRank") ?: ""
                val about = document.getString("about").orEmpty()
                val requirements = document.getString("requirements").orEmpty()
                val startTime = document.getString("startTime").orEmpty()
                val endTime = document.getString("endTime").orEmpty()
                val days = (document.get("days") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()

                val ownerTimeZone = document.getString("ownerTimeZone")
                val count = document.getLong("currentPlayers") ?: 1L
                val max = document.getLong("maxPlayers") ?: 5L
                val ownerId = document.getString("ownerId")
                val logoId = document.getString("logoId")

                findViewById<TextView>(R.id.textTeamName).text = name
                findViewById<TextView>(R.id.textMemberCount).text =
                    "$count/$max Members · $mode"
                findViewById<TextView>(R.id.textGame).text = game
                findViewById<TextView>(R.id.textRanks).text =
                    "${minRank.ifBlank { "Any" }} – ${maxRank.ifBlank { "Any" }}"
                findViewById<TextView>(R.id.textAbout).text =
                    about.ifBlank { "No description provided" }
                findViewById<TextView>(R.id.textRequirements).text =
                    requirements.ifBlank { "No additional requirements" }
                // Play time in the viewer's phone time zone, plus the team's own
                // time when it is different.
                val viewerTime = TeamScheduleFormatter.formatForViewer(
                    startTime, endTime, days, ownerTimeZone
                )
                val teamTime = TeamScheduleFormatter.formatTeamTime(
                    startTime, endTime, days, ownerTimeZone
                )
                findViewById<TextView>(R.id.textPlayTime).text =
                    if (teamTime == null) viewerTime
                    else "$viewerTime\nTeam's local time: $teamTime"

                // Show Edit Team only to the team owner
                val currentUid = FirebaseAuth.getInstance().currentUser?.uid

                val joinButton = findViewById<Button>(R.id.buttonRequestJoin)
                val editButton = findViewById<Button>(R.id.buttonEditTeam)

                if (currentUid != null && currentUid == ownerId) {

                    // Owner can edit, but doesn't need to request to join
                    editButton.visibility = View.VISIBLE
                    joinButton.visibility = View.GONE

                    editButton.setOnClickListener {
                        val intent = Intent(
                            this,
                            EditTeamActivity::class.java
                        )

                        intent.putExtra("TEAM_ID", teamId)
                        startActivity(intent)
                    }

                } else {

                    // Other players cannot edit
                    editButton.visibility = View.GONE

                    joinButton.visibility = View.VISIBLE
                    TeamJoinButton.bind(
                        joinButton,
                        teamId,
                        ownerId,
                        document.get("memberIds") as? List<*>,
                        count,
                        max,
                        "Request to Join"
                    )
                }

                showLeaveAndDelete(teamId, ownerId, document.get("memberIds") as? List<*>)
                showTeamChatEntry(teamId, ownerId, document.get("memberIds") as? List<*>, document.getString("teamName"))

                // Logo loading is added in Step 4
                showTeamLogo(logoId)
            }
    }

    private fun loadMembers(teamId: String) {
        membersListener = db.collection("teams")
            .document(teamId)
            .collection("members")
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    Toast.makeText(
                        this,
                        FriendlyErrors.message("Couldn't load the members.", error),
                        Toast.LENGTH_LONG
                    ).show()
                    return@addSnapshotListener
                }

                val container = findViewById<LinearLayout>(R.id.layoutMembers)
                container.removeAllViews()

                val currentUid = FirebaseAuth.getInstance().currentUser?.uid
                val documents = snapshot?.documents.orEmpty()
                val viewerIsOwner = documents.any {
                    it.getString("userId") == currentUid && it.getString("role") == "owner"
                }

                documents.forEach { member ->
                    val userId = member.getString("userId") ?: return@forEach
                    val role = member.getString("role") ?: "member"
                    val canRemove = viewerIsOwner && role != "owner"
                    val row = TeamMemberRow.create(this, role, canRemove) { name ->
                        confirmRemoveMember(teamId, userId, name)
                    }
                    if (container.childCount == 0) row.hideDivider()
                    container.addView(row.view)

                    // Look up the member's display name
                    db.collection("users").document(userId).get()
                        .addOnSuccessListener { userDoc ->
                            row.setName(
                                userDoc.getString("displayName")
                                    ?: userDoc.getString("username")
                                    ?: "Player"
                            )
                        }
                        .addOnFailureListener {
                            row.setName("Player")
                        }
                }
            }
    }

    private fun showLeaveAndDelete(teamId: String, ownerId: String?, memberIds: List<*>?) {
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        val isOwner = currentUid != null && currentUid == ownerId
        val isMember = currentUid != null && memberIds?.contains(currentUid) == true

        val leaveButton = findViewById<Button>(R.id.buttonLeaveTeam)
        val deleteButton = findViewById<Button>(R.id.buttonDeleteTeam)

        // Members (not the owner) can leave. They don't need the Join button.
        if (isMember && !isOwner) {
            findViewById<Button>(R.id.buttonRequestJoin).visibility = View.GONE
            leaveButton.visibility = View.VISIBLE
            leaveButton.setOnClickListener { confirmLeave(teamId, currentUid!!) }
        } else {
            leaveButton.visibility = View.GONE
        }

        // Only the owner can delete the team.
        if (isOwner) {
            deleteButton.visibility = View.VISIBLE
            deleteButton.setOnClickListener { confirmDeleteTeam(teamId) }
        } else {
            deleteButton.visibility = View.GONE
        }
    }

    /**
     * The owner and members get the team group chat icon in the top bar.
     * A signed-in player who is not in the team gets "Message owner" next
     * to Request to Join.
     */
    private fun showTeamChatEntry(teamId: String, ownerId: String?, memberIds: List<*>?, teamName: String?) {
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        val isOwner = currentUid != null && currentUid == ownerId
        val isMember = currentUid != null && memberIds?.contains(currentUid) == true

        val chatIcon = findViewById<View>(R.id.layoutTeamMessages)
        if (currentUid != null && (isOwner || isMember)) {
            chatIcon.visibility = View.VISIBLE
            findViewById<View>(R.id.buttonTeamMessages).setOnClickListener {
                TeamChatEntry.openGroupChat(this, teamId, teamName)
            }
            if (groupChatBadge == null) {
                groupChatBadge = TeamGroupChatBadge.listen(
                    FirebaseFirestore.getInstance(),
                    teamId,
                    currentUid,
                    findViewById(R.id.textTeamMessagesBadge)
                )
            }
        } else {
            chatIcon.visibility = View.GONE
            groupChatBadge?.stop()
            groupChatBadge = null
            findViewById<View>(R.id.textTeamMessagesBadge).visibility = View.GONE
        }

        val messageOwner = findViewById<Button>(R.id.buttonMessageOwner)
        if (currentUid != null && ownerId != null && !isOwner && !isMember) {
            messageOwner.visibility = View.VISIBLE
            messageOwner.setOnClickListener {
                TeamChatEntry.openOwnerChat(this, teamId, ownerId)
            }
        } else {
            messageOwner.visibility = View.GONE
        }
    }

    private fun confirmLeave(teamId: String, uid: String) {
        AlertDialog.Builder(this)
            .setTitle("Leave team?")
            .setMessage("You will need to send a new join request to come back.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Leave") { _, _ ->
                TeamMembershipRepository.removeMember(teamId, uid)
                    .addOnSuccessListener {
                        Toast.makeText(this, "You left the team", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, FriendlyErrors.message("Couldn't leave the team.", it), Toast.LENGTH_LONG).show()
                    }
            }
            .show()
    }

    private fun confirmRemoveMember(teamId: String, memberUid: String, name: String) {
        AlertDialog.Builder(this)
            .setTitle("Remove $name?")
            .setMessage("$name will be removed from the team.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove") { _, _ ->
                TeamMembershipRepository.removeMember(teamId, memberUid)
                    .addOnSuccessListener {
                        Toast.makeText(this, "$name was removed", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, FriendlyErrors.message("Couldn't remove $name.", it), Toast.LENGTH_LONG).show()
                    }
            }
            .show()
    }

    private fun confirmDeleteTeam(teamId: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete team?")
            .setMessage("The team, its members list and its join requests will be deleted. This cannot be undone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                // Stop listening first so the screen doesn't report "Team not found".
                teamListener?.remove()
                membersListener?.remove()
                teamListener = null
                membersListener = null
                TeamMembershipRepository.deleteTeam(teamId)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Team deleted", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, FriendlyErrors.message("Couldn't delete the team.", it), Toast.LENGTH_LONG).show()
                        loadTeam(teamId)
                        loadMembers(teamId)
                    }
            }
            .show()
    }

    private fun showTeamLogo(logoId: String?) {
        val imageView = findViewById<ImageView>(R.id.imageTeamLogo)

        imageView.setImageResource(
            TeamLogoHelper.getDrawableId(this, logoId)
        )
    }

    private fun showTeamGone(message: String) {
        if (isFinishing || isDestroyed) return
        teamListener?.remove()
        membersListener?.remove()
        teamListener = null
        membersListener = null
        groupChatBadge?.stop()
        groupChatBadge = null
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onDestroy() {
        teamListener?.remove()
        membersListener?.remove()
        groupChatBadge?.stop()
        super.onDestroy()
    }
}
