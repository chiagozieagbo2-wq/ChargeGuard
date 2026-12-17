package com.chargeguard.app.service
import android.app.*
import android.content.*
import android.os.BatteryManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.chargeguard.app.MainActivity
import com.chargeguard.app.data.Prefs
import com.chargeguard.app.ui.AlarmActivity

class BatteryMonitorService : Service() {
    private var wasCharging = false
    private var fullAlarmFired = false
    private var receiver: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_ALARM") {
            AlarmPlayer.stop(this)
            return START_STICKY
        }
        if (intent?.action == "STOP_MONITORING") {
            Prefs.setMonitoring(this, false)
            AlarmPlayer.stop(this)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        Prefs.setMonitoring(this, true)
        createChannel()
        startForeground(1, buildNotification("Monitoring battery"))
        registerBatteryReceiver()
        return START_STICKY
    }

    private fun registerBatteryReceiver() {
        if (receiver != null) return
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val percent = if (level >= 0 && scale > 0) level * 100 / scale else 0
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

                if (charging && !wasCharging) {
                    fullAlarmFired = false
                    if (Prefs.startAlarmEnabled(context)) {
                        AlarmPlayer.start(context, loop = false)
                    }
                }
                if (!charging) fullAlarmFired = false

                if (charging && percent >= 100 && !fullAlarmFired && Prefs.fullAlarmEnabled(context)) {
                    fullAlarmFired = true
                    AlarmPlayer.start(context, loop = true)
                    val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        putExtra("percent", percent)
                    }
                    try { context.startActivity(alarmIntent) } catch (e: Exception) {}
                }
                wasCharging = charging
                val manager = getSystemService(NotificationManager::class.java)
                manager.notify(1, buildNotification("Battery $percent% - " + if (charging) "Charging" else "Not charging"))
            }
        }
        registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    private fun createChannel() {
        val channel = NotificationChannel("monitor", "Battery Monitoring", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, "monitor")
            .setContentTitle("ChargeGuard is monitoring")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        receiver?.let { try { unregisterReceiver(it) } catch (e: Exception) {} }
        super.onDestroy()
    }
}
