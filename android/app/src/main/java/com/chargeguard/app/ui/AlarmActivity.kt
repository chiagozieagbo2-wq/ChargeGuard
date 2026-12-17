package com.chargeguard.app.ui
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chargeguard.app.service.BatteryMonitorService

class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        val percent = intent.getIntExtra("percent", 100)
        setContent { ChargeGuardTheme { AlarmScreen(percent) { finish() } } }
    }
}

@Composable
fun AlarmScreen(percent: Int, onStop: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().background(Bg).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("BATTERY FULL", color = AlarmRed, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("$percent%", color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Bold)
        Text("Unplug your charger", color = Text2, fontSize = 18.sp)
        Spacer(Modifier.height(48.dp))
        Button(
            onClick = {
                val intent = Intent(context, BatteryMonitorService::class.java).apply { action = "STOP_ALARM" }
                context.startService(intent)
                onStop()
            },
            colors = ButtonDefaults.buttonColors(containerColor = AlarmRed),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(72.dp)
        ) {
            Text("STOP ALARM", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
