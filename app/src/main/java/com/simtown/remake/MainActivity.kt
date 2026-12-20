package com.simtown.remake

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Sims3J2meRemake()
            }
        }
    }
}

val SimsBluePanel = Color(0xE612325B)
val SimsBlueBorder = Color(0xFF4BA3E3)
val SimsGreenPlumbob = Color(0xFF39D353)

@Composable
fun Sims3J2meRemake() {
    val ctx = LocalContext.current
    var inGame by remember { mutableStateOf(false) }

    val splashBg = remember { JarAssets.loadBitmap(ctx, "splash_bg_01.png") }
    val titleLogo = remember {
        JarAssets.loadBitmap(ctx, "title_sims3.png") ?: JarAssets.loadBitmap(ctx, "splash_sims3.png")
    }

    if (!inGame) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF0D254C)),
            contentAlignment = Alignment.Center
        ) {
            splashBg?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.None
                )
            }
            Box(modifier = Modifier.fillMaxSize().background(Color(0x66061326)))
            Column(
                modifier = Modifier
                    .width(260.dp)
                    .background(SimsBluePanel, RoundedCornerShape(12.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                titleLogo?.let {
                    Image(
                        bitmap = it,
                        contentDescription = "The Sims 3",
                        modifier = Modifier.height(54.dp),
                        filterQuality = FilterQuality.None
                    )
                }
                J2meMenuButton("Продолжить игру") { JarAssets.playSelectSound(ctx); inGame = true }
                J2meMenuButton("Новая игра") { inGame = true }
                J2meMenuButton("Настройки") { inGame = true }
            }
        }
        return
    }

    val eng = remember { GameEngine() }
    val s = eng.sim
    val prefs = remember { ctx.getSharedPreferences("simtown_save_v4", android.content.Context.MODE_PRIVATE) }
    LaunchedEffect(Unit) {
        val savedMoney = prefs.getInt("simoleons", -1)
        if (savedMoney >= 0) {
            eng.sim = eng.sim.copy(
                simoleons = savedMoney,
                day = prefs.getInt("day", 1),
                hour = prefs.getInt("hour", 8),
                minute = prefs.getInt("minute", 0)
            )
        }
    }
    LaunchedEffect(s.simoleons, s.day, s.hour, s.minute) {
        prefs.edit()
            .putInt("simoleons", s.simoleons)
            .putInt("day", s.day)
            .putInt("hour", s.hour)
            .putInt("minute", s.minute)
            .apply()
    }
    val tile = eng.currentTile()
    var activeModal by remember { mutableStateOf<String?>(null) } // null, "SHOP", "HOME"
    var actionQueue by remember { mutableStateOf(listOf<String>()) }
    var zoom by remember { mutableStateOf(1.55f) }

    val simPortrait = remember { JarAssets.loadCleanPortrait(ctx) }

    fun pushAction(label: String) {
        actionQueue = (actionQueue + label).takeLast(3)
        eng.action()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF163A5F), Color(0xFF1F4E29))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val baseTileW = 140f * zoom
        val baseTileH = 70f * zoom

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(zoom) {
                    detectTapGestures { tap ->
                        val ox = size.width / 2f
                        val oy = size.height * 0.20f
                        eng.mapTiles.minByOrNull { t ->
                            val cx = ox + (t.x - t.y) * (baseTileW / 2f)
                            val cy = oy + (t.x + t.y) * (baseTileH / 2f)
                            abs(tap.x - cx) + abs(tap.y - cy) * 1.35f
                        }?.let {
                            eng.moveTo(it.x, it.y)
                            actionQueue = (actionQueue + it.type.shortTag.ifEmpty { "Идти" }).takeLast(3)
                        }
                    }
                }
        ) {
            val ox = size.width / 2f
            val oy = size.height * 0.20f

            // Сортируем тайлы по глубине (x + y), чтобы здания перекрывались корректно
            eng.mapTiles.sortedBy { it.x + it.y }.forEach { t ->
                val cx = ox + (t.x - t.y) * (baseTileW / 2f)
                val cy = oy + (t.x + t.y) * (baseTileH / 2f)

                val ground = Path().apply {
                    moveTo(cx, cy - baseTileH / 2f)
                    lineTo(cx + baseTileW / 2f, cy)
                    lineTo(cx, cy + baseTileH / 2f)
                    lineTo(cx - baseTileW / 2f, cy)
                    close()
                }
                drawPath(ground, Color(t.type.baseColor))
                drawPath(ground, Color(0x44000000), style = Stroke(2f))

                if (t.type == TileType.ROAD) {
                    drawLine(
                        color = Color(0xAAFEF08A),
                        start = Offset(cx - baseTileW * 0.12f, cy - baseTileH * 0.06f),
                        end = Offset(cx + baseTileW * 0.12f, cy + baseTileH * 0.06f),
                        strokeWidth = 3f
                    )
                }

                // Объёмные 3D-домики без обрезанных атласов
                if (t.type in listOf(TileType.HOME, TileType.SHOP, TileType.OFFICE)) {
                    val hWall = 34f * zoom
                    val leftW = Path().apply {
                        moveTo(cx - baseTileW * 0.30f, cy - 2f)
                        lineTo(cx, cy + baseTileH * 0.24f)
                        lineTo(cx, cy + baseTileH * 0.24f - hWall)
                        lineTo(cx - baseTileW * 0.30f, cy - 2f - hWall)
                        close()
                    }
                    val rightW = Path().apply {
                        moveTo(cx + baseTileW * 0.30f, cy - 2f)
                        lineTo(cx, cy + baseTileH * 0.24f)
                        lineTo(cx, cy + baseTileH * 0.24f - hWall)
                        lineTo(cx + baseTileW * 0.30f, cy - 2f - hWall)
                        close()
                    }
                    val roof = Path().apply {
                        moveTo(cx, cy - baseTileH * 0.42f - hWall)
                        lineTo(cx + baseTileW * 0.34f, cy - 2f - hWall)
                        lineTo(cx, cy + baseTileH * 0.24f - hWall)
                        lineTo(cx - baseTileW * 0.34f, cy - 2f - hWall)
                        close()
                    }
                    drawPath(leftW, Color(0xFFE2E8F0))
                    drawPath(rightW, Color(0xFF94A3B8))
                    drawPath(roof, Color(t.type.roofColor))
                    drawPath(roof, Color(0x66000000), style = Stroke(2f))
                }

                // Сим точно по центру тайла + пламбоб
                if (t.x == s.gridX && t.y == s.gridY) {
                    drawOval(Color(0x66000000), Offset(cx - 14f, cy - 5f), Size(28f, 12f))
                    drawRect(Color(0xFF2563EB), Offset(cx - 7f, cy - 24f), Size(14f, 18f))
                    drawCircle(Color(0xFFFDE68A), 7f, Offset(cx, cy - 31f))

                    val py = cy - 56f
                    val plumbob = Path().apply {
                        moveTo(cx, py - 12f)
                        lineTo(cx + 7f, py)
                        lineTo(cx, py + 12f)
                        lineTo(cx - 7f, py)
                        close()
                    }
                    drawPath(plumbob, SimsGreenPlumbob)
                    drawPath(plumbob, Color.White, style = Stroke(1.5f))
                }
            }
        }

        // Очередь действий + бейдж участка
        Column(
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            actionQueue.forEach { act ->
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(SimsBluePanel, RoundedCornerShape(8.dp))
                        .border(1.5.dp, SimsBlueBorder, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(act.take(4), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

            Box(
                modifier = Modifier
                    .background(SimsBluePanel, RoundedCornerShape(6.dp))
                    .border(1.dp, SimsBlueBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("${tile.type.title} • ${s.statusLog}", color = Color(0xFFBAE6FD), fontSize = 10.sp, maxLines = 1)
            }
        }

        // Время + § + зум
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .background(SimsBluePanel, RoundedCornerShape(10.dp))
                .border(1.5.dp, SimsBlueBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Дн.${s.day} %02d:%02d".format(s.hour, s.minute),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = "${s.simoleons} §",
                color = Color(0xFF4ADE80),
                fontWeight = FontWeight.Black,
                fontSize = 14.sp
            )
            SmallTagBtn("-") { zoom = (zoom - 0.2f).coerceAtLeast(1.0f) }
            SmallTagBtn("+") { zoom = (zoom + 0.2f).coerceAtMost(2.2f) }
        }

        // Нижний левый HUD: портрет (с выравниванием по верху) + шкалы
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .background(SimsBluePanel, RoundedCornerShape(12.dp))
                .border(1.5.dp, SimsBlueBorder, RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E3A8A))
                    .border(2.dp, SimsGreenPlumbob, CircleShape),
                contentAlignment = Alignment.TopCenter
            ) {
                if (simPortrait != null) {
                    Image(
                        bitmap = simPortrait,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        filterQuality = FilterQuality.None
                    )
                } else {
                    Text(s.name.take(1), color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.width(120.dp)) {
                SegmentedNeedBar("Еда", s.hunger)
                SegmentedNeedBar("Сон", s.energy)
                SegmentedNeedBar("Фан", s.funLevel)
                SegmentedNeedBar("Душ", s.hygiene)
            }
        }

        // Нижние кнопки
        Row(
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            J2meHudButton("Лавка") {
                eng.moveTo(5, 1)
                activeModal = if (activeModal == "SHOP") null else "SHOP"
            }
            J2meHudButton("Дом") {
                eng.moveTo(1, 1)
                activeModal = if (activeModal == "HOME") null else "HOME"
            }
            J2meHudButton("Работа") {
                eng.moveTo(5, 5)
                pushAction("Раб")
            }
            Button(
                onClick = { pushAction(tile.type.shortTag.ifEmpty { "ОК" }) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.5.dp, Color(0xFF86EFAC), RoundedCornerShape(10.dp))
            ) {
                Text(tile.type.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // Диалог дома (внутренние действия вместо одной кнопки)
        if (activeModal == "HOME") {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(340.dp)
                    .background(SimsBluePanel, RoundedCornerShape(12.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ДОМ СИМА", color = Color(0xFF93C5FD), fontWeight = FontWeight.Black)
                        Text("✕", color = Color.White, modifier = Modifier.clickable { activeModal = null })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        J2meMenuButton("Поесть") { JarAssets.playSelectSound(ctx); eng.eat(); actionQueue = (actionQueue + "Еда").takeLast(3); activeModal = null }
                    }
                    J2meMenuButton("Выспаться и душ") { pushAction("Дом"); activeModal = null }
                }
            }
        }

        // Витрина магазина
        if (activeModal == "SHOP") {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(420.dp)
                    .background(SimsBluePanel, RoundedCornerShape(12.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ВИТРИНА МАГАЗИНА", color = Color(0xFFFBBF24), fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("✕", color = Color.White, modifier = Modifier.clickable { activeModal = null })
                    }
                    eng.shopInventory.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x660A192F), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${item.name} (${item.stock}шт) • ${item.sellPrice}§", color = Color.White, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SmallTagBtn("-5") { eng.changePrice(item.id, -5) }
                                SmallTagBtn("+5") { eng.changePrice(item.id, 5) }
                                SmallTagBtn("+Товар") { eng.buyStock(item.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedNeedBar(label: String, value: Int) {
    val activeSegments = (value / 10).coerceIn(0, 10)
    val segColor = when {
        value >= 60 -> Color(0xFF4ADE80)
        value >= 30 -> Color(0xFFFACC15)
        else -> Color(0xFFF87171)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color(0xFFBAE6FD), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            for (i in 1..10) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .background(if (i <= activeSegments) segColor else Color(0xFF1E3A5F), RoundedCornerShape(1.dp))
                )
            }
        }
    }
}

@Composable
fun J2meMenuButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun J2meHudButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(SimsBluePanel, RoundedCornerShape(10.dp))
            .border(1.5.dp, SimsBlueBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun SmallTagBtn(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(Color(0xFF1D4ED8), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
