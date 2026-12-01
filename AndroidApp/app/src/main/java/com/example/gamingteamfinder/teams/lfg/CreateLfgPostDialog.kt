package com.example.gamingteamfinder.teams.lfg

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Spinner
import android.widget.Toast
import com.example.gamingteamfinder.R
import com.google.firebase.auth.FirebaseAuth

/** Dialog where a player writes a new LFG post. Replaces their old post. */
object CreateLfgPostDialog {

    fun show(context: Context, onPublished: () -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Toast.makeText(context, "Please sign in first", Toast.LENGTH_SHORT).show()
            return
        }

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_create_lfg_post, null)
        val radioLeague = view.findViewById<RadioButton>(R.id.radioLfgLeague)
        val radioRanked = view.findViewById<RadioButton>(R.id.radioLfgRanked)
        val spinnerPlayers = view.findViewById<Spinner>(R.id.spinnerLfgPlayers)
        val spinnerDuration = view.findViewById<Spinner>(R.id.spinnerLfgDuration)
        val editNote = view.findViewById<EditText>(R.id.editLfgNote)

        spinnerPlayers.adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            LfgPost.PLAYERS_NEEDED.map { "$it player${if (it == 1L) "" else "s"}" }
        )
        spinnerDuration.adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            LfgPost.DURATIONS_HOURS.map { "$it hour${if (it == 1L) "" else "s"}" }
        )

        val dialog = AlertDialog.Builder(context)
            .setTitle("New LFG Post")
            .setView(view)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Post", null)
            .create()

        dialog.setOnShowListener {
            val postButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            postButton.setOnClickListener {
                postButton.isEnabled = false
                LfgPostRepository.publish(
                    ownerId = uid,
                    game = if (radioLeague.isChecked) LfgPost.GAMES[0] else LfgPost.GAMES[1],
                    gameMode = if (radioRanked.isChecked) LfgPost.MODES[0] else LfgPost.MODES[1],
                    playersNeeded = LfgPost.PLAYERS_NEEDED[spinnerPlayers.selectedItemPosition],
                    durationHours = LfgPost.DURATIONS_HOURS[spinnerDuration.selectedItemPosition],
                    note = editNote.text.toString()
                ).addOnSuccessListener {
                    Toast.makeText(context, "Post published", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    onPublished()
                }.addOnFailureListener {
                    postButton.isEnabled = true
                    Toast.makeText(context, "Couldn't publish: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }
}
