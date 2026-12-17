package com.chargeguard.app

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.chargeguard.app.data.Prefs
import com.chargeguard.app.service.BatteryMonitorService
import com.chargeguard.app.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent { ChargeGuardTheme { Dashboard() } }
    }
}

@Composable
fun Dashboard() {
    val context = LocalContext.current
    var level by remember { mutableIntStateOf(0) }
    var charging by remember { mutableStateOf(false) }
    var monitoring by remember { mutableStateOf(Prefs.isMonitoring(context)) }
    var startAlarm by remember { mutableStateOf(Prefs.startAlarmEnabled(context)) }
    var fullAlarm by remember { mutableStateOf(Prefs.fullAlarmEnabled(context)) }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (l >= 0 && s > 0) level = l * 100 / s
                val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose { context.unregisterReceiver(receiver) }
    }

    Column(
        Modifier.fillMaxSize().background(Bg).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text("ChargeGuard", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Green)
        Text("Never overcharge overnight again", color = Text2)
        Spacer(Modifier.height(24.dp))
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$level%", fontSize = 72.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(if (charging) "Charging" else "Not charging", color = if (charging) Green else Text2, fontSize = 18.sp)
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(progress = { level / 100f }, color = Green, trackColor = Bg2, modifier = Modifier.fillMaxWidth().height(10.dp))
                Spacer(Modifier.height(12.dp))
                Text(if (monitoring) "Monitoring: ON" else "Monitoring: OFF", color = if (monitoring) Green else Text2, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val intent = Intent(context, BatteryMonitorService::class.java)
                if (monitoring) {
                    intent.action = "STOP_MONITORING"
                    context.startService(intent)
                    monitoring = false
                } else {
                    ContextCompat.startForegroundService(context, intent)
                    monitoring = true
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (monitoring) AlarmRed else Green),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (monitoring) "STOP MONITORING" else "START MONITORING", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Spacer(Modifier.height(20.dp))
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Charging-start alarm", color = Color.White)
                    Switch(checked = startAlarm, onCheckedChange = { startAlarm = it; Prefs.setStartAlarm(context, it) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Full-battery alarm (100%)", color = Color.White)
                    Switch(checked = fullAlarm, onCheckedChange = { fullAlarm = it; Prefs.setFullAlarm(context, it) })
                }
            }
        }
    }
}
