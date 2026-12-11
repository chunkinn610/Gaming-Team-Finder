package com.example.gamingteamfinder.teams.lfg

import com.example.gamingteamfinder.utils.FriendlyErrors
import com.example.gamingteamfinder.navigation.BottomNavBar

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
 * A post stays up for 2 hours, or until End Post. Once it ends, it shows
 * greyed out ("Deleted" or "Expired") for about a minute, then disappears.
 * A new post is allowed 15 minutes after the old one ended.
 */
class LfgActivity : AppCompatActivity() {

    private var postsListener: ListenerRegistration? = null
    private var ownPostListener: ListenerRegistration? = null
    private var allPosts: List<LfgPost> = emptyList()
    private var ownPost: LfgPost? = null

    // When this phone first saw each post as ended (owner uid -> millis).
    // Ended posts stay greyed out for ENDED_SHOWN_SECONDS after that.
    private val endedSeenAt = mutableMapOf<String, Long>()

    private lateinit var postsContainer: LinearLayout
    private lateinit var emptyText: TextView
    private lateinit var filterGroup: RadioGroup
    private lateinit var createButton: Button

    // Re-draws every 10 seconds so "Ends in", ended posts and the wait time stay current.
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            render()
            updateCreateButton()
            handler.postDelayed(this, 10_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lfg)
        BottomNavBar.attach(this, BottomNavBar.Tab.LFG)

        postsContainer = findViewById(R.id.layoutLfgPosts)
        emptyText = findViewById(R.id.textLfgEmpty)
        filterGroup = findViewById(R.id.radioGroupLfgFilter)
        createButton = findViewById(R.id.buttonCreateLfg)

        findViewById<View>(R.id.buttonBack).setOnClickListener { finish() }
        createButton.setOnClickListener { onCreateClicked() }
        filterGroup.setOnCheckedChangeListener { _, _ -> render() }
    }

    override fun onStart() {
        super.onStart()
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        uid?.let { LfgSeenStore.markSeen(this, it) }

        emptyText.text = "Loading posts..."
        emptyText.visibility = View.VISIBLE
        postsListener = LfgPostRepository.listenToActivePosts(
            onPosts = { posts ->
                allPosts = posts
                uid?.let { LfgSeenStore.markSeen(this, it) }
                render()
            },
            onError = { error ->
                emptyText.text = FriendlyErrors.message("Couldn't load posts.", error)
                emptyText.visibility = View.VISIBLE
            }
        )
        if (uid != null) {
            ownPostListener = LfgPostRepository.listenToOwnPost(uid) { post ->
                ownPost = post
                updateCreateButton()
            }
        }
        handler.postDelayed(tick, 10_000)
    }

    override fun onStop() {
        handler.removeCallbacks(tick)
        postsListener?.remove()
        ownPostListener?.remove()
        postsListener = null
        ownPostListener = null
        super.onStop()
    }

    /** Minutes left before a new post is allowed, or 0 when the player can post now. */
    private fun minutesUntilCanPost(): Long {
        val post = ownPost ?: return 0
        if (post.isActive()) return -1
        val left = post.nextPostAllowedAtMillis() - System.currentTimeMillis()
        return if (left <= 0) 0 else (left + 59_999) / 60_000
    }

    private fun updateCreateButton() {
        val wait = minutesUntilCanPost()
        createButton.text = when {
            wait < 0 -> "Your post is live · ${timeLeftText()} left"
            wait > 0 -> "Post again in $wait min"
            else -> "Create LFG Post"
        }
        createButton.alpha = if (wait == 0L) 1f else 0.6f
    }

    /** Time left on the player's own active post, e.g. "1 h 40 min" or "25 min". */
    private fun timeLeftText(): String {
        val millis = (ownPost?.expiresAt?.toDate()?.time ?: 0L) - System.currentTimeMillis()
        val minutes = maxOf(1L, (millis + 59_999) / 60_000)
        return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"
    }

    private fun onCreateClicked() {
        val wait = minutesUntilCanPost()
        when {
            wait < 0 -> Toast.makeText(
                this, "End your current post before making a new one", Toast.LENGTH_SHORT
            ).show()
            wait > 0 -> Toast.makeText(
                this, "You can post again in $wait min", Toast.LENGTH_SHORT
            ).show()
            else -> CreateLfgPostDialog.show(this) { }
        }
    }

    private fun render() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val game = when (filterGroup.checkedRadioButtonId) {
            R.id.radioLfgFilterLeague -> LfgPost.GAMES[0]
            R.id.radioLfgFilterValorant -> LfgPost.GAMES[1]
            else -> null
        }
        val now = System.currentTimeMillis()
        // Active posts, plus posts that ended less than a minute ago (greyed out).
        // Your own post first, then active ones.
        val posts = allPosts
            .filter { post ->
                if (post.isActive()) {
                    endedSeenAt.remove(post.ownerId)
                    true
                } else {
                    val seenAt = endedSeenAt.getOrPut(post.ownerId) { now }
                    now - seenAt < LfgPost.ENDED_SHOWN_SECONDS * 1000
                }
            }
            .filter { game == null || it.game == game }
            .sortedWith(compareBy<LfgPost>({ if (it.ownerId == uid) 0 else 1 }, { if (it.isActive()) 0 else 1 }))

        postsContainer.removeAllViews()
        if (posts.isEmpty()) {
            emptyText.text = "No one is looking for a group right now. Be the first to post!"
            emptyText.visibility = View.VISIBLE
            return
        }
        emptyText.visibility = View.GONE

        posts.forEach { post ->
            postsContainer.addView(
                LfgPostCard.create(
                    this,
                    post,
                    isMine = post.ownerId == uid,
                    onViewProfile = { openProfile(post.ownerId) },
                    onEndPost = { confirmEndPost(post.ownerId) }
                )
            )
        }
    }

    private fun openProfile(playerUid: String) {
        val intent = Intent(this, PlayerDetailActivity::class.java)
        intent.putExtra("PLAYER_UID", playerUid)
        startActivity(intent)
    }

    private fun confirmEndPost(ownerId: String) {
        AlertDialog.Builder(this)
            .setTitle("End your post?")
            .setMessage("You can make a new post 15 minutes after it ends.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("End Post") { _, _ ->
                LfgPostRepository.endPost(ownerId)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Post ended", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, FriendlyErrors.message("Couldn't end your post.", it), Toast.LENGTH_LONG).show()
                    }
            }
            .show()
    }
}
