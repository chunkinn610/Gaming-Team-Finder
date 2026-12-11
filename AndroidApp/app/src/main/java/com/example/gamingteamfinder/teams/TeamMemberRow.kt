package com.example.gamingteamfinder.teams

import androidx.core.content.ContextCompat
import com.example.gamingteamfinder.R

import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * One row in the Team Details member list: initials, name, an "Owner" chip
 * for the team owner and, when the viewer owns the team, a Remove button.
 * Rows after the first start with a thin divider.
 */
class TeamMemberRow private constructor(
    val view: View,
    private val avatarView: TextView,
    private val nameView: TextView,
    private val divider: View
) {
    private var name = "Player"

    fun setName(value: String) {
        name = value
        nameView.text = value
        avatarView.text = value.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    }

    /** The first row in the list has no divider above it. */
    fun hideDivider() {
        divider.visibility = View.GONE
    }

    companion object {
        fun create(
            context: Context,
            role: String,
            canRemove: Boolean,
            onRemove: (name: String) -> Unit
        ): TeamMemberRow {
            val density = context.resources.displayMetrics.density
            fun dp(value: Int) = (value * density).toInt()
            fun color(id: Int) = ContextCompat.getColor(context, id)

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
            }
            val divider = View(context).apply {
                setBackgroundColor(color(R.color.gtf_border))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
            }
            root.addView(divider)

            val body = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(10), 0, dp(10))
            }
            root.addView(body)

            val avatar = TextView(context).apply {
                text = "?"
                gravity = Gravity.CENTER
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(color(R.color.gtf_primary))
                setBackgroundResource(R.drawable.bg_circle_primary_soft)
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            }
            body.addView(avatar)

            val nameView = TextView(context).apply {
                text = "Loading member..."
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(color(R.color.gtf_text))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = dp(12) }
            }
            body.addView(nameView)

            val row = TeamMemberRow(root, avatar, nameView, divider)

            if (role == "owner") {
                body.addView(TextView(context).apply {
                    text = "Owner"
                    textSize = 11f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(color(R.color.gtf_primary))
                    setBackgroundResource(R.drawable.bg_chip_primary_soft)
                    setPadding(dp(10), dp(3), dp(10), dp(3))
                })
            }

            if (canRemove) {
                body.addView(TextView(context).apply {
                    text = "Remove"
                    textSize = 12f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(color(R.color.gtf_danger))
                    setBackgroundResource(R.drawable.bg_button_danger_outline)
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    isClickable = true
                    isFocusable = true
                    contentDescription = "Remove member"
                    setOnClickListener { onRemove(row.name) }
                })
            }
            return row
        }
    }
}
