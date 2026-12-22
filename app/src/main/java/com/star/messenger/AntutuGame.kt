package com.star.messenger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val GamePurple = Color(0xFF8B5CF6)
private val GameBg = Color(0xFF160D27)

@Composable
fun AntutuGameScreen(onBack: () -> Unit) {
    var temperature by remember { mutableIntStateOf(35) }
    var score by remember { mutableLongStateOf(0L) }
    var power by remember { mutableIntStateOf(100) }
    var cooler by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var exploded by remember { mutableStateOf(false) }

    LaunchedEffect(running, cooler) {
        while (running && !exploded) {
            delay(850)
            temperature = (temperature + if (cooler) -3 else 5).coerceIn(25, 100)
            if (temperature >= 100) {
                temperature = 100
                running = false
                exploded = true
            } else {
                if (temperature >= 80) power = (power - 9).coerceAtLeast(15)
                else power = (power + 3).coerceAtMost(100)
                score += power * 125L
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(GameBg).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← STAR", color = Color.White) }
            Spacer(Modifier.weight(1f))
            Text("ANTUTU: ПЕРЕГРЕВ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
        }
        Spacer(Modifier.height(18.dp))
        Text("ВИРТУАЛЬНЫЙ БЕНЧМАРК", color = Color(0xFFC9A7FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text("%,d".format(score), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
        Text("очков производительности", color = Color(0xFFB8A9CC), fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2A1B40)),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (exploded) "💥 ВИРТУАЛЬНЫЙ ВЗРЫВ!" else "ТЕМПЕРАТУРА", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("$temperature°C", color = when {
                    temperature >= 90 -> Color(0xFFFF5B61)
                    temperature >= 80 -> Color(0xFFFFB45C)
                    else -> Color(0xFF7EE7C1)
                }, fontSize = 54.sp, fontWeight = FontWeight.Black)
                LinearProgressIndicator(
                    progress = { temperature / 100f },
                    modifier = Modifier.fillMaxWidth().height(13.dp),
                    color = if (temperature >= 80) Color(0xFFFF5B61) else GamePurple,
                    trackColor = Color(0xFF49365E)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        exploded -> "Раунд завершён. Телефон спасать не нужно — это игра!"
                        temperature >= 80 -> "ТРОТТЛИНГ! Мощность снижается"
                        else -> "Температура в безопасной игровой зоне"
                    },
                    color = Color(0xFFE2D6F2), textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Мощность", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("$power%", color = Color.White, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { power / 100f },
                    modifier = Modifier.fillMaxWidth().height(9.dp),
                    color = Color(0xFFB58AFF),
                    trackColor = Color(0xFF49365E)
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF241735)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("❄️ КУЛЕР", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(if (cooler) "Охлаждение включено: −3°C за ход" else "Охлаждение выключено", color = Color(0xFFC8B9DB))
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { cooler = !cooler },
                    colors = ButtonDefaults.buttonColors(containerColor = if (cooler) Color(0xFF087EAA) else GamePurple),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (cooler) "ВЫКЛЮЧИТЬ КУЛЕР" else "ВКЛЮЧИТЬ КУЛЕР") }
            }
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (exploded) {
                    temperature = 35; score = 0L; power = 100; exploded = false; cooler = false; running = true
                } else running = !running
            },
            enabled = !exploded || true,
            colors = ButtonDefaults.buttonColors(containerColor = if (running) Color(0xFFB45B62) else GamePurple),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text(
                when {
                    exploded -> "НОВЫЙ РАУНД"
                    running -> "ПРИОСТАНОВИТЬ ТЕСТ"
                    score == 0L -> "ЗАПУСТИТЬ ANTUTU"
                    else -> "ПРОДОЛЖИТЬ ТЕСТ"
                },
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "80°C — троттлинг • 100°C — игровой взрыв\nНикакого реального нагрева: все показатели симулируются.",
            color = Color(0xFFB8A9CC), fontSize = 11.sp, textAlign = TextAlign.Center
        )
    }
}
