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
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.example.gamingteamfinder.R
import com.google.firebase.Timestamp

/** Builds the card for one LFG post. Ended posts are greyed out with "Deleted" or "Expired". */
object LfgPostCard {

    fun create(
        context: Context,
        post: LfgPost,
        isMine: Boolean,
        onViewProfile: () -> Unit,
        onEndPost: () -> Unit
    ): View {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        fun color(@ColorRes res: Int) = ContextCompat.getColor(context, res)
        val ended = !post.isActive()

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(
                    color(
                        when {
                            ended -> R.color.gtf_surface_alt
                            isMine -> R.color.gtf_primary_soft
                            else -> R.color.gtf_surface
                        }
                    )
                )
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), color(R.color.gtf_border))
            }
            if (ended) alpha = 0.6f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }

        fun addText(value: String, size: Float, bold: Boolean = false, @ColorRes textColor: Int = R.color.gtf_text) {
            card.addView(TextView(context).apply {
                text = value
                textSize = size
                setTextColor(color(textColor))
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
        addText("Needs $needed more player${if (needed == 1L) "" else "s"}", 14f, textColor = R.color.gtf_primary)
        if (post.note.isNotBlank()) addText("\"${post.note}\"", 14f, textColor = R.color.gtf_text_muted)
        if (ended) {
            addText(if (post.endedByOwner) "Deleted" else "Expired", 15f, bold = true, textColor = R.color.gtf_text_muted)
        } else {
            addText(endsText(post.expiresAt), 12f, textColor = R.color.gtf_text_muted)
        }

        // Ended posts have no buttons; they disappear after a few minutes.
        if (!ended) {
            val button = Button(context).apply {
                text = if (isMine) "End Post" else "View Profile"
                isAllCaps = false
                setTypeface(null, Typeface.BOLD)
                // End Post is an outline button; View Profile is the primary button
                backgroundTintList = null
                if (isMine) {
                    setBackgroundResource(R.drawable.bg_button_outline)
                    setTextColor(color(R.color.gtf_text))
                } else {
                    setBackgroundResource(R.drawable.bg_button_primary_selector)
                    setTextColor(ContextCompat.getColorStateList(context, R.color.text_on_primary_button))
                }
                setPadding(dp(18), 0, dp(18), 0)
                setOnClickListener { if (isMine) onEndPost() else onViewProfile() }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(42)
                ).apply { topMargin = dp(10) }
            }
            card.addView(button)
        }
        return card
    }

    private fun endsText(expiresAt: Timestamp?): String {
        if (expiresAt == null) return ""
        val minutes = (expiresAt.toDate().time - System.currentTimeMillis()) / 60000
        return when {
            minutes < 1 -> "Ends in less than 1 min"
            minutes < 60 -> "Ends in $minutes min"
            else -> "Ends in ${minutes / 60} h ${minutes % 60} min"
        }
    }
}
