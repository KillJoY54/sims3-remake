package com.simtown.remake

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Sims3JarRemakeApp()
            }
        }
    }
}

@Composable
fun Sims3JarRemakeApp() {
    val ctx = LocalContext.current
    var showTitle by remember { mutableStateOf(true) }
    val titleBmp = remember {
        JarAssets.loadBitmap(ctx, "title_sims3.png")
            ?: JarAssets.loadBitmap(ctx, "splash_sims3.png")
    }
    val splashBg = remember { JarAssets.loadBitmap(ctx, "splash_bg_01.png") }

    if (showTitle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A192F))
                .clickable { showTitle = false },
            contentAlignment = Alignment.Center
        ) {
            splashBg?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (titleBmp != null) {
                    Image(
                        bitmap = titleBmp,
                        contentDescription = "The Sims 3",
                        modifier = Modifier.fillMaxWidth(0.85f)
                    )
                } else {
                    Text(
                        text = "THE SIMS 3 MOBILE",
                        color = Color(0xFF60A5FA),
                        fontWeight = FontWeight.Black,
                        fontSize = 26.sp
                    )
                }
                Button(
                    onClick = { showTitle = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                ) {
                    Text("ИГРАТЬ (REMAKE)", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val eng = remember { GameEngine() }
    val s = eng.sim
    val tile = eng.currentTile()
    var tab by remember { mutableStateOf("MAP") }

    val simPortrait = remember {
        JarAssets.loadBitmap(ctx, "sims_m_1_1_cas.png")
            ?: JarAssets.loadBitmap(ctx, "sims_f_1_1_cas.png")
            ?: JarAssets.loadBitmap(ctx, "icon.png")
    }
    val simSprite = remember {
        JarAssets.loadBitmap(ctx, "sims_m_1_1_sw.png")
            ?: JarAssets.loadBitmap(ctx, "sims_f_1_1_sw.png")
    }
    val macroHouses = remember { JarAssets.loadBitmap(ctx, "macromap_houses.png") }
    val hudSmall = remember { JarAssets.loadBitmap(ctx, "hud_icons_small.png") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1320))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF13243B))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                hudSmall?.let {
                    Image(bitmap = it, contentDescription = null, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(
                        text = "День ${s.day}  %02d:%02d".format(s.hour, s.minute),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = s.statusLog,
                        color = Color(0xFF93C5FD),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "${s.simoleons} §",
                color = Color(0xFF6EE7B7),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                "MAP" -> {
                    val tileW = 112f
                    val tileH = 56f
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0E1A2B))
                            .pointerInput(Unit) {
                                detectTapGestures { tap ->
                                    val ox = size.width / 2f
                                    val oy = size.height * 0.22f
                                    eng.mapTiles.minByOrNull { t ->
                                        val cx = ox + (t.x - t.y) * (tileW / 2f)
                                        val cy = oy + (t.x + t.y) * (tileH / 2f)
                                        abs(tap.x - cx) + abs(tap.y - cy) * 1.4f
                                    }?.let { eng.moveTo(it.x, it.y) }
                                }
                            }
                    ) {
                        val ox = size.width / 2f
                        val oy = size.height * 0.22f
                        eng.mapTiles.forEach { t ->
                            val cx = ox + (t.x - t.y) * (tileW / 2f)
                            val cy = oy + (t.x + t.y) * (tileH / 2f)
                            val ground = Path().apply {
                                moveTo(cx, cy - tileH / 2f)
                                lineTo(cx + tileW / 2f, cy)
                                lineTo(cx, cy + tileH / 2f)
                                lineTo(cx - tileW / 2f, cy)
                                close()
                            }
                            drawPath(ground, Color(t.type.baseColor))
                            drawPath(ground, Color(0xFF0F172A), style = Stroke(1.5f))

                            if (t.type in listOf(TileType.HOME, TileType.SHOP, TileType.OFFICE)) {
                                val hWall = 26f
                                val roof = Path().apply {
                                    moveTo(cx, cy - tileH * 0.45f - hWall)
                                    lineTo(cx + tileW * 0.36f, cy - 4f - hWall)
                                    lineTo(cx, cy + tileH * 0.28f - hWall)
                                    lineTo(cx - tileW * 0.36f, cy - 4f - hWall)
                                    close()
                                }
                                drawPath(roof, Color(t.type.roofColor))
                            }
                            if (t.x == s.gridX && t.y == s.gridY) {
                                val py = cy - 44f
                                val plumbob = Path().apply {
                                    moveTo(cx, py - 14f)
                                    lineTo(cx + 9f, py)
                                    lineTo(cx, py + 14f)
                                    lineTo(cx - 9f, py)
                                    close()
                                }
                                drawPath(plumbob, Color(0xFF22C55E))
                                drawCircle(Color.White, 5f, Offset(cx, cy - 6f))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color(0xCC0B1320))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        macroHouses?.let {
                            Image(bitmap = it, contentDescription = null, modifier = Modifier.size(36.dp))
                        }
                        listOf(
                            Triple("Дом", 1, 1),
                            Triple("Лавка", 4, 1),
                            Triple("Офис", 4, 4),
                            Triple("Парк", 1, 4)
                        ).forEach { (lbl, x, y) ->
                            OutlinedButton(
                                onClick = { eng.moveTo(x, y) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(lbl, fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                    simSprite?.let {
                        Image(
                            bitmap = it,
                            contentDescription = null,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(56.dp)
                        )
                    }
                }
                "SHOP" -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF111C2D))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Магазинчик • Витрина и цены",
                            color = Color(0xFFFBBF24),
                            fontWeight = FontWeight.Bold
                        )
                        eng.shopInventory.forEach { item ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C2D47))) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${item.name} (${item.stock} шт.)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Закуп ${item.buyCost} § • Цена ${item.sellPrice} §",
                                            color = Color(0xFF93C5FD),
                                            fontSize = 12.sp
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(
                                            onClick = { eng.changePrice(item.id, -5) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) { Text("-5", fontSize = 11.sp) }
                                        Button(
                                            onClick = { eng.changePrice(item.id, 5) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) { Text("+5", fontSize = 11.sp) }
                                        Button(
                                            onClick = { eng.buyStock(item.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) { Text("Закуп", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text(
                            text = "Сим: ${s.name} • ${s.mood}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101D30))
                .border(1.dp, Color(0xFF28436B))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (simPortrait != null) {
                Image(bitmap = simPortrait, contentDescription = null, modifier = Modifier.size(52.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color(0xFF22C55E), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(s.name.take(1), color = Color.Black, fontWeight = FontWeight.Black)
                }
            }
            Column(
                modifier = Modifier.weight(1f).padding(start = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(
                    "Еда" to s.hunger,
                    "Сон" to s.energy,
                    "Фан" to s.funLevel,
                    "Душ" to s.hygiene
                ).forEach { (lbl, v) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = lbl,
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp,
                            modifier = Modifier.width(34.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(9.dp)
                                .background(Color(0xFF1E293B), RoundedCornerShape(3.dp))
                        ) {
                            val barColor = when {
                                v >= 65 -> Color(0xFF22C55E)
                                v >= 35 -> Color(0xFFEAB308)
                                else -> Color(0xFFEF4444)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(v / 100f)
                                    .fillMaxHeight()
                                    .background(barColor, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF09101A))
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(onClick = { tab = "MAP" }, modifier = Modifier.weight(0.8f)) {
                Text("Карта", fontSize = 12.sp)
            }
            Button(
                onClick = { eng.moveTo(4, 1); tab = "SHOP" },
                modifier = Modifier.weight(0.9f)
            ) {
                Text("Лавка", fontSize = 12.sp)
            }
            Button(
                onClick = { eng.action() },
                modifier = Modifier.weight(1.3f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
            ) {
                Text(
                    text = "Дело (${tile.type.shortTag.ifEmpty { "OK" }})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
