package com.chargeguard.app.data
import android.content.Context
object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("chargeguard", Context.MODE_PRIVATE)
    fun setMonitoring(c: Context, v: Boolean) = p(c).edit().putBoolean("monitoring", v).apply()
    fun isMonitoring(c: Context) = p(c).getBoolean("monitoring", false)
    fun startAlarmEnabled(c: Context) = p(c).getBoolean("start_alarm", true)
    fun fullAlarmEnabled(c: Context) = p(c).getBoolean("full_alarm", true)
    fun setStartAlarm(c: Context, v: Boolean) = p(c).edit().putBoolean("start_alarm", v).apply()
    fun setFullAlarm(c: Context, v: Boolean) = p(c).edit().putBoolean("full_alarm", v).apply()
}
