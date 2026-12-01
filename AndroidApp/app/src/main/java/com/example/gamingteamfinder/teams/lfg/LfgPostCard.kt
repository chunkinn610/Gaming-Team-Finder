package com.example.gamingteamfinder.teams.lfg

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.google.firebase.Timestamp

/** Builds the card shown for one LFG post. */
object LfgPostCard {

    fun create(
        context: Context,
        post: LfgPost,
        isMine: Boolean,
        onViewProfile: () -> Unit,
        onDelete: () -> Unit
    ): View {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (isMine) "#EDE7F6" else "#F2F2F2"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }

        fun addText(value: String, size: Float, bold: Boolean = false, color: String = "#222222") {
            card.addView(TextView(context).apply {
                text = value
                textSize = size
                setTextColor(Color.parseColor(color))
                if (bold) setTypeface(null, Typeface.BOLD)
            })
        }

        addText(if (isMine) "${post.displayName} (your post)" else post.displayName, 17f, bold = true)
        val details = listOf(
            post.game,
            post.gameMode,
            post.rank.ifBlank { "Rank not set" },
            post.role.ifBlank { "Any role" }
        ).filter { it.isNotBlank() }.joinToString(" · ")
        addText(details, 14f)
        val needed = post.playersNeeded
        addText("Needs $needed more player${if (needed == 1L) "" else "s"}", 14f, color = "#6C4FB3")
        if (post.note.isNotBlank()) addText("\"${post.note}\"", 14f, color = "#444444")
        addText(expiresText(post.expiresAt), 12f, color = "#777777")

        val button = Button(context).apply {
            text = if (isMine) "Delete Post" else "View Profile"
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(if (isMine) "#C62828" else "#6C4FB3")
            )
            setOnClickListener { if (isMine) onDelete() else onViewProfile() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        card.addView(button)
        return card
    }

    private fun expiresText(expiresAt: Timestamp?): String {
        if (expiresAt == null) return ""
        val minutes = (expiresAt.toDate().time - System.currentTimeMillis()) / 60000
        return when {
            minutes <= 0 -> "Expired"
            minutes < 60 -> "Ends in $minutes min"
            else -> "Ends in ${minutes / 60} h ${minutes % 60} min"
        }
    }
}
