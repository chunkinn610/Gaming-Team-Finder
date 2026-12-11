package com.example.gamingteamfinder.teams

import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton

/**
 * Finds the rank buttons in a rank grid. Each rank image sits in a small
 * column with its name below it, so the buttons are not direct children
 * of the grid. A rank button is a Button or ImageButton whose tag holds the
 * rank name ("Iron", "Gold", ...).
 */
object RankButtons {

    @JvmStatic
    fun findIn(group: ViewGroup): List<View> {
        val result = mutableListOf<View>()
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if ((child is Button || child is ImageButton) && child.tag != null) {
                result.add(child)
            } else if (child is ViewGroup) {
                result.addAll(findIn(child))
            }
        }
        return result
    }
}
