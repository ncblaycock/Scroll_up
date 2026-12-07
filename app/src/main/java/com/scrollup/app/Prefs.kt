package com.scrollup.app

import android.content.Context
import android.content.SharedPreferences

/** Small wrapper around the settings shared by the activity and the service. */
object Prefs {
    const val FILE = "scrollup_prefs"
    const val KEY_SHOW_AREA = "show_area"
    const val KEY_HAPTICS = "haptics"
    const val KEY_EXTRA_HEIGHT_DP = "extra_height_dp"

    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun showArea(p: SharedPreferences) = p.getBoolean(KEY_SHOW_AREA, false)
    fun haptics(p: SharedPreferences) = p.getBoolean(KEY_HAPTICS, true)
    fun extraHeightDp(p: SharedPreferences) = p.getInt(KEY_EXTRA_HEIGHT_DP, 0)
}
