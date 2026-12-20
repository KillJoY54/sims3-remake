package com.simtown.remake
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Screen() } }
    }
}

@Composable
fun Screen() {
    val eng = remember { GameEngine() }; val s = eng.sim; val tile = eng.currentTile()
    Column(Modifier.fillMaxSize().background(Color(0xFF1A222D)).padding(12.dp)) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF263242), RoundedCornerShape(12.dp)).padding(12.dp), Arrangement.SpaceBetween) {
            Text("День ${s.day} • %02d:%02d".format(s.hour, s.minute), color = Color.White, fontWeight = FontWeight.Bold)
            Text("${s.simoleons} §", color = Color(0xFF7CE38B), fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF131922), RoundedCornerShape(16.dp))) {
            Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { tap ->
                    val ox = size.width / 2f; val oy = size.height * 0.24f
                    eng.mapTiles.minByOrNull { t ->
                        abs(tap.x - (ox + (t.x - t.y) * 65f)) + abs(tap.y - (oy + (t.x + t.y) * 34f))
                    }?.let { eng.moveTo(it) }
                }
            }) {
                val ox = size.width / 2f; val oy = size.height * 0.24f
                eng.mapTiles.forEach { t ->
                    val cx = ox + (t.x - t.y) * 65f; val cy = oy + (t.x + t.y) * 34f
                    val p = Path().apply { moveTo(cx, cy-34f); lineTo(cx+65f, cy); lineTo(cx, cy+34f); lineTo(cx-65f, cy); close() }
                    drawPath(p, Color(t.type.colorHex))
                    if (t.x == s.gridX && t.y == s.gridY) drawCircle(Color.White, 10f, Offset(cx, cy))
                }
            }
            Text(s.statusLog, color = Color.White, modifier = Modifier.align(Alignment.TopCenter).padding(8.dp).background(Color(0xAA000000), RoundedCornerShape(8.dp)).padding(8.dp))
        }
        if (tile.type == TileType.SHOP) {
            Spacer(Modifier.height(8.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF263242))) {
                Column(Modifier.padding(10.dp)) {
                    Text("Магазинчик", color = Color(0xFFF3B700), fontWeight = FontWeight.Bold)
                    eng.shopInventory.forEach { item ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("${item.name} (${item.stock} шт.) • ${item.sellPrice} §", color = Color.White, fontSize = 13.sp)
                            Button(onClick = { eng.buyStock(item.id) }) { Text("+${item.buyCost}§", fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().background(Color(0xFF263242), RoundedCornerShape(14.dp)).padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Еда:${s.hunger}%", color = Color(0xFF4ADE80)); Text("Сон:${s.energy}%", color = Color(0xFF4ADE80))
                Text("Фан:${s.funLevel}%", color = Color(0xFF4ADE80)); Text("Душ:${s.hygiene}%", color = Color(0xFF4ADE80))
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = { eng.action() }, Modifier.fillMaxWidth()) { Text("Действие: ${tile.type.title}") }
        }
    }
}
