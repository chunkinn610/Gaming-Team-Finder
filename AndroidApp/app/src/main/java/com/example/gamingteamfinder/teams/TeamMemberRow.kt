package com.example.gamingteamfinder.teams

import androidx.core.content.ContextCompat
import com.example.gamingteamfinder.R

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * One row in the Team Details member list: "Name (role)" and, for the
 * team owner, a Remove button.
 */
class TeamMemberRow private constructor(
    val view: View,
    private val nameView: TextView,
    private val role: String
) {
    private var name = "Player"

    fun setName(value: String) {
        name = value
        nameView.text = "$value ($role)"
    }

    companion object {
        fun create(
            context: Context,
            role: String,
            canRemove: Boolean,
            onRemove: (name: String) -> Unit
        ): TeamMemberRow {
            val density = context.resources.displayMetrics.density
            val layout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((8 * density).toInt(), (6 * density).toInt(), (8 * density).toInt(), (6 * density).toInt())
            }
            val nameView = TextView(context).apply {
                text = "Loading member... ($role)"
                textSize = 16f
                setTextColor(ContextCompat.getColor(context, R.color.gtf_text_muted))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            layout.addView(nameView)

            val row = TeamMemberRow(layout, nameView, role)

            if (canRemove) {
                val remove = Button(context).apply {
                    text = "Remove"
                    isAllCaps = false
                    textSize = 12f
                    setTextColor(Color.WHITE)
                    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.gtf_danger))
                    setOnClickListener { onRemove(row.name) }
                }
                layout.addView(remove)
            }
            return row
        }
    }
}
