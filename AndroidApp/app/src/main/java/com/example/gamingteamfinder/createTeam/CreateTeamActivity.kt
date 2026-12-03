package com.example.gamingteamfinder.createTeam

import com.example.gamingteamfinder.navigation.BottomNavBar

import androidx.core.content.ContextCompat

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.gamingteamfinder.R
import android.app.TimePickerDialog
import android.widget.TimePicker
import java.util.Calendar
import android.widget.ImageButton
import android.graphics.Color
import android.widget.EditText
import android.widget.CheckBox
import android.widget.RadioGroup
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import android.widget.ImageView
import android.content.Intent
import com.example.gamingteamfinder.teamDetails.TeamDetailsActivity
import android.app.AlertDialog
import java.time.ZoneId
import com.example.gamingteamfinder.teams.RankButtons

class CreateTeamActivity : AppCompatActivity() {

    private val maxTeamSize = 5
    private var selectedLogoId: String = "team_logo_01"

    private lateinit var leagueRanksLayout: GridLayout
    private lateinit var valorantRanksLayout: GridLayout

    private lateinit var radioLeague: RadioButton
    private lateinit var radioValorant: RadioButton


    // Stores the rank buttons currently selected
    private val selectedRanks = mutableListOf<View>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_team)
        BottomNavBar.attach(this, BottomNavBar.Tab.NONE)
        // Back button
        val buttonBack = findViewById<Button>(R.id.buttonBack)

        buttonBack.setOnClickListener {
            finish()
        }

        val buttonChooseLogo = findViewById<Button>(
            R.id.buttonChooseLogo
        )

        buttonChooseLogo.setOnClickListener {
            showLogoPicker()
        }

        leagueRanksLayout = findViewById(R.id.leagueRanksLayout)
        valorantRanksLayout = findViewById(R.id.valorantRanksLayout)

        radioLeague = findViewById(R.id.radioLeague)
        radioValorant = findViewById(R.id.radioValorant)

        setupGameButtons()
        setupRankButtons()

        val buttonStartTime = findViewById<Button>(R.id.buttonStartTime)
        val buttonEndTime = findViewById<Button>(R.id.buttonEndTime)

        buttonStartTime.setOnClickListener {
            showTimePicker(buttonStartTime)
        }

        buttonEndTime.setOnClickListener {
            showTimePicker(buttonEndTime)
        }

        // Create Team button
        val buttonCreateTeam = findViewById<Button>(
            R.id.buttonCreateTeam
        )

        buttonCreateTeam.setOnClickListener {
            saveTeamToFirestore()
        }
    }

    private fun showLogoPicker() {

        val logoIds = (1..8).map {
            "team_logo_%02d".format(it)
        }

        val grid = GridLayout(this).apply {
            columnCount = 4
            setPadding(24, 24, 24, 24)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Choose a Team Logo")
            .setView(grid)
            .setNegativeButton("Cancel", null)
            .create()

        var foundLogos = 0

        logoIds.forEach { logoId ->

            val resourceId = resources.getIdentifier(
                logoId,
                "drawable",
                packageName
            )

            if (resourceId != 0) {

                foundLogos++

                val logoView = ImageView(this).apply {

                    setImageResource(resourceId)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setPadding(8, 8, 8, 8)

                    layoutParams = GridLayout.LayoutParams().apply {
                        width = (72 * resources.displayMetrics.density).toInt()
                        height = (72 * resources.displayMetrics.density).toInt()
                    }

                    contentDescription = logoId

                    setOnClickListener {

                        selectedLogoId = logoId

                        // Find the preview ImageView in CreateTeamActivity
                        this@CreateTeamActivity.findViewById<ImageView>(
                            R.id.imageTeamLogo
                        ).setImageResource(resourceId)

                        dialog.dismiss()
                    }
                }

                grid.addView(logoView)
            }
        }

        if (foundLogos == 0) {
            Toast.makeText(
                this,
                "No team logos found in drawable folder",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        dialog.show()
    }

    private fun showTimePicker(button: Button) {

        val calendar = Calendar.getInstance()

        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val timePickerDialog = TimePickerDialog(
            this,
            android.R.style.Theme_Holo_Light_Dialog_NoActionBar,
            { _: TimePicker, selectedHour: Int, selectedMinute: Int ->

                val hour12 = when {
                    selectedHour % 12 == 0 -> 12
                    else -> selectedHour % 12
                }

                val amPm = if (selectedHour >= 12) "PM" else "AM"

                val formattedTime = String.format(
                    java.util.Locale.US,
                    "%d:%02d %s",
                    hour12,
                    selectedMinute,
                    amPm
                )

                button.text = formattedTime
            },
            hour,
            minute,
            false
        )

        timePickerDialog.show()
    }

    private fun setupGameButtons() {

        radioLeague.setOnClickListener {

            clearRankSelection()

            leagueRanksLayout.visibility = View.VISIBLE
            valorantRanksLayout.visibility = View.GONE
        }

        radioValorant.setOnClickListener {

            clearRankSelection()

            valorantRanksLayout.visibility = View.VISIBLE
            leagueRanksLayout.visibility = View.GONE
        }
    }

    private fun setupRankButtons() {

        setupButtonsInsideLayout(leagueRanksLayout)
        setupButtonsInsideLayout(valorantRanksLayout)
    }

    private fun setupButtonsInsideLayout(layout: GridLayout) {

        for (view in RankButtons.findIn(layout)) {
            view.setOnClickListener {
                selectRank(view)
            }
        }
    }

    private fun selectRank(button: View) {

        // If already selected, deselect it
        if (selectedRanks.contains(button)) {

            selectedRanks.remove(button)
            button.isSelected = false

            // Return to original gray color
            button.setBackgroundColor(
                ContextCompat.getColor(this@CreateTeamActivity, R.color.gtf_surface_alt)
            )

            return
        }

        // Prevent selecting more than 2 ranks
        if (selectedRanks.size >= 2) {

            Toast.makeText(
                this,
                "You can only select 2 ranks",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Select rank
        selectedRanks.add(button)
        button.isSelected = true

        // Change background to purple
        button.setBackgroundColor(
            ContextCompat.getColor(this@CreateTeamActivity, R.color.gtf_primary)
        )
    }

    private fun clearRankSelection() {

        for (button in selectedRanks) {

            button.isSelected = false

            button.setBackgroundColor(
                ContextCompat.getColor(this@CreateTeamActivity, R.color.gtf_surface_alt)
            )
        }

        selectedRanks.clear()

    }


    private fun saveTeamToFirestore() {

        // 1. Check that the user is signed in
        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            Toast.makeText(this, "Please sign in first", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Get team name
        val teamName = findViewById<EditText>(
            R.id.editTeamName
        ).text.toString().trim()

        if (teamName.isBlank()) {
            Toast.makeText(this, "Enter a team name", Toast.LENGTH_SHORT).show()
            return
        }

        // 3. Get selected game
        val game = when {
            radioLeague.isChecked -> "League of Legends"
            radioValorant.isChecked -> "Valorant"
            else -> {
                Toast.makeText(this, "Select a game", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // 4. Get selected ranks
        if (selectedRanks.size != 2) {
            Toast.makeText(this, "Select exactly 2 ranks", Toast.LENGTH_SHORT).show()
            return
        }

        val rankOrder = if (game == "League of Legends") {
            listOf(
                "Iron", "Bronze", "Silver", "Gold",
                "Platinum", "Emerald", "Diamond",
                "Master", "Grandmaster", "Challenger"
            )
        } else {
            listOf(
                "Iron", "Bronze", "Silver", "Gold",
                "Platinum", "Diamond", "Ascendant",
                "Immortal", "Radiant"
            )
        }

        val ranks = selectedRanks.map {
            it.tag.toString()
        }.sortedBy {
            rankOrder.indexOf(it)
        }

        if (ranks.any { it !in rankOrder }) {
            Toast.makeText(this, "Invalid rank selection", Toast.LENGTH_SHORT).show()
            return
        }

        // 5. Get game mode
        val gameMode = when {
            findViewById<RadioButton>(R.id.radioRanked).isChecked -> "Ranked"
            findViewById<RadioButton>(R.id.radioCasual).isChecked -> "Casual"
            else -> {
                Toast.makeText(this, "Select a game mode", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // 6. Get play times
        val startTime = findViewById<Button>(
            R.id.buttonStartTime
        ).text.toString()

        val endTime = findViewById<Button>(
            R.id.buttonEndTime
        ).text.toString()

        if (startTime == "Start Time" || endTime == "End Time") {
            Toast.makeText(this, "Select play times", Toast.LENGTH_SHORT).show()
            return
        }

        // 7. Get selected days
        val dayOptions = listOf(
            R.id.checkMonday to "Monday",
            R.id.checkTuesday to "Tuesday",
            R.id.checkWednesday to "Wednesday",
            R.id.checkThursday to "Thursday",
            R.id.checkFriday to "Friday",
            R.id.checkSaturday to "Saturday",
            R.id.checkSunday to "Sunday"
        )

        val selectedDays = dayOptions.filter {
            findViewById<CheckBox>(it.first).isChecked
        }.map {
            it.second
        }

        if (selectedDays.isEmpty()) {
            Toast.makeText(this, "Select at least one day", Toast.LENGTH_SHORT).show()
            return
        }

        // 8. Get voice chat preference
        val voiceGroup = findViewById<RadioGroup>(
            R.id.voiceRadioGroup
        )

        if (voiceGroup.checkedRadioButtonId == -1) {
            Toast.makeText(this, "Select voice chat preference", Toast.LENGTH_SHORT).show()
            return
        }

        val voiceChat = findViewById<RadioButton>(
            R.id.radioVoiceYes
        ).isChecked

        // 9. Get optional descriptions
        val about = findViewById<EditText>(
            R.id.editAbout
        ).text.toString().trim()

        val requirements = findViewById<EditText>(
            R.id.editRequirements
        ).text.toString().trim()

        // 10. Prepare Firestore
        val db = FirebaseFirestore.getInstance()

        // Times are entered in the owner's phone time zone; viewers see them
        // converted to their own phone time zone (TeamScheduleFormatter).
        val ownerTimeZone = ZoneId.systemDefault().id

        val teamRef = db.collection("teams").document()

        val teamData = hashMapOf<String, Any>(
            "teamId" to teamRef.id,
            "teamName" to teamName,
            "logoId" to selectedLogoId,
            "ownerId" to user.uid,
            "ownerTimeZone" to ownerTimeZone,
            "game" to game,
            "minRank" to ranks[0],
            "maxRank" to ranks[1],
            "gameMode" to gameMode,
            "maxPlayers" to maxTeamSize,
            "currentPlayers" to 1,
            "memberIds" to listOf(user.uid),
            "startTime" to startTime,
            "endTime" to endTime,
            "days" to selectedDays,
            "voiceChat" to voiceChat,
            "about" to about,
            "requirements" to requirements,
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp()
        )

        val memberRef = teamRef.collection("members")
            .document(user.uid)

        val memberData = hashMapOf<String, Any>(
            "userId" to user.uid,
            "role" to "owner",
            "joinedAt" to FieldValue.serverTimestamp()
        )

        val createButton = findViewById<Button>(
            R.id.buttonCreateTeam
        )

        createButton.isEnabled = false

        val batch = db.batch()
        batch.set(teamRef, teamData)
        batch.set(memberRef, memberData)

        batch.commit()
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Team created successfully!",
                    Toast.LENGTH_LONG
                ).show()

                val intent = Intent(
                    this,
                    TeamDetailsActivity::class.java
                )

                intent.putExtra("TEAM_ID", teamRef.id)

                startActivity(intent)
                finish()
            }
            .addOnFailureListener { exception ->
                createButton.isEnabled = true

                Toast.makeText(
                    this,
                    "Failed to save team: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}