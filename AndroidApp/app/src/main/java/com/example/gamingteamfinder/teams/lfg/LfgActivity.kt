package com.example.gamingteamfinder.teams.lfg

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.gamingteamfinder.PlayerDetailActivity
import com.example.gamingteamfinder.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration

/**
 * Looking For Group: short posts like "Gold Support, need 2 for ranked now".
 * Posts end by themselves after 1 to 6 hours.
 */
class LfgActivity : AppCompatActivity() {

    private var listener: ListenerRegistration? = null
    private var allPosts: List<LfgPost> = emptyList()

    private lateinit var postsContainer: LinearLayout
    private lateinit var emptyText: TextView
    private lateinit var filterGroup: RadioGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lfg)

        postsContainer = findViewById(R.id.layoutLfgPosts)
        emptyText = findViewById(R.id.textLfgEmpty)
        filterGroup = findViewById(R.id.radioGroupLfgFilter)

        findViewById<Button>(R.id.buttonBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.buttonCreateLfg).setOnClickListener {
            CreateLfgPostDialog.show(this) { }
        }
        filterGroup.setOnCheckedChangeListener { _, _ -> render() }
    }

    override fun onStart() {
        super.onStart()
        emptyText.text = "Loading posts..."
        emptyText.visibility = View.VISIBLE
        listener = LfgPostRepository.listenToActivePosts(
            onPosts = { posts ->
                allPosts = posts
                render()
            },
            onError = { error ->
                emptyText.text = "Couldn't load posts: ${error.message}"
                emptyText.visibility = View.VISIBLE
            }
        )
    }

    override fun onStop() {
        listener?.remove()
        listener = null
        super.onStop()
    }

    private fun render() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val game = when (filterGroup.checkedRadioButtonId) {
            R.id.radioLfgFilterLeague -> LfgPost.GAMES[0]
            R.id.radioLfgFilterValorant -> LfgPost.GAMES[1]
            else -> null
        }
        // Your own post first, then the rest.
        val posts = allPosts
            .filter { game == null || it.game == game }
            .sortedBy { if (it.ownerId == uid) 0 else 1 }

        postsContainer.removeAllViews()
        if (posts.isEmpty()) {
            emptyText.text = "No one is looking for a group right now. Be the first to post!"
            emptyText.visibility = View.VISIBLE
            return
        }
        emptyText.visibility = View.GONE

        posts.forEach { post ->
            val isMine = post.ownerId == uid
            postsContainer.addView(
                LfgPostCard.create(
                    this,
                    post,
                    isMine,
                    onViewProfile = { openProfile(post.ownerId) },
                    onDelete = { confirmDelete(post.ownerId) }
                )
            )
        }
    }

    private fun openProfile(playerUid: String) {
        val intent = Intent(this, PlayerDetailActivity::class.java)
        intent.putExtra("PLAYER_UID", playerUid)
        startActivity(intent)
    }

    private fun confirmDelete(ownerId: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete your post?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                LfgPostRepository.delete(ownerId)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Post deleted", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Couldn't delete: ${it.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .show()
    }
}
