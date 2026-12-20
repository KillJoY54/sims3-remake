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
        // Альбомный режим как на экранах классических J2ME / смартфонов
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Sims3J2meRemake()
            }
        }
    }
}

// Цвета фирменного интерфейса The Sims 3 Mobile (J2ME)
val SimsBlueDark = Color(0xFF0A1D37)
val SimsBluePanel = Color(0xE612325B)
val SimsBlueBorder = Color(0xFF4BA3E3)
val SimsGreenPlumbob = Color(0xFF39D353)

@Composable
fun Sims3J2meRemake() {
    val ctx = LocalContext.current
    var inGame by remember { mutableStateOf(false) }

    val splashBg = remember { JarAssets.loadBitmap(ctx, "splash_bg_01.png") }
    val titleLogo = remember { JarAssets.loadBitmap(ctx, "title_sims3.png") ?: JarAssets.loadBitmap(ctx, "splash_sims3.png") }

    if (!inGame) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0D254C)),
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
            // Фирменное меню J2ME по центру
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
                } ?: Text("THE SIMS 3", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)

                J2meMenuButton("Продолжить игру") { inGame = true }
                J2meMenuButton("Новая игра") { inGame = true }
                J2meMenuButton("Настройки") { inGame = true }
            }
        }
        return
    }

    val eng = remember { GameEngine() }
    val s = eng.sim
    val tile = eng.currentTile()
    var activeModal by remember { mutableStateOf<String?>(null) } // null, "SHOP", "NEEDS"
    var actionQueue by remember { mutableStateOf(listOf<String>()) }

    // Вырезаем ОДНОГО сима (первый кадр из сетки) и один домик из атласа
    val simStanding = remember { JarAssets.cropGrid(ctx, "sims_m_1_1_sw.png", cols = 6, rows = 4, col = 0, row = 0) }
    val simPortrait = remember { JarAssets.cropGrid(ctx, "sims_m_1_1_cas.png", cols = 4, rows = 2, col = 0, row = 0) }
    val houseSprite = remember { JarAssets.cropGrid(ctx, "macromap_houses.png", cols = 4, rows = 2, col = 0, row = 0) }
    val shopSprite = remember { JarAssets.cropGrid(ctx, "macromap_houses.png", cols = 4, rows = 2, col = 1, row = 0) }
    val officeSprite = remember { JarAssets.cropGrid(ctx, "macromap_houses.png", cols = 4, rows = 2, col = 2, row = 0) }

    fun triggerAction(label: String) {
        actionQueue = (actionQueue + label).takeLast(3)
        eng.action()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF2A5C2A))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. ИГРОВОЕ ПОЛЕ НА ВЕСЬ ЭКРАН (Изометрическая карта городка)
        val tileW = 180f
        val tileH = 90f
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val ox = size.width / 2f
                        val oy = size.height * 0.22f
                        eng.mapTiles.minByOrNull { t ->
                            val cx = ox + (t.x - t.y) * (tileW / 2f)
                            val cy = oy + (t.x + t.y) * (tileH / 2f)
                            abs(tap.x - cx) + abs(tap.y - cy) * 1.4f
                        }?.let {
                            eng.moveTo(it.x, it.y)
                            actionQueue = (actionQueue + it.type.shortTag.ifEmpty { "Идти" }).takeLast(3)
                        }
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
                // Текстурированная трава / асфальт с градиентом
                val baseC = Color(t.type.baseColor)
                drawPath(ground, baseC)
                drawPath(ground, Color(0x33000000), style = Stroke(2f))

                // Разметка на дорогах как в Sims 3
                if (t.type == TileType.ROAD) {
                    drawLine(
                        color = Color(0x88FACC15),
                        start = Offset(cx - 14f, cy - 7f),
                        end = Offset(cx + 14f, cy + 7f),
                        strokeWidth = 3f
                    )
                }

                // Отрисовка спрайтов зданий из JAR (если вырезались) или аккуратных 3D-домиков
                val bSprite = when (t.type) {
                    TileType.HOME -> houseSprite
                    TileType.SHOP -> shopSprite
                    TileType.OFFICE -> officeSprite
                    else -> null
                }

                if (bSprite != null) {
                    drawImage(
                        image = bSprite,
                        dstOffset = IntOffset((cx - 56f).toInt(), (cy - 78f).toInt()),
                        dstSize = IntSize(112, 96),
                        filterQuality = FilterQuality.None
                    )
                } else if (t.type in listOf(TileType.HOME, TileType.SHOP, TileType.OFFICE)) {
                    val hWall = 44f
                    val leftW = Path().apply {
                        moveTo(cx - tileW * 0.34f, cy - 4f); lineTo(cx, cy + tileH * 0.3f)
                        lineTo(cx, cy + tileH * 0.3f - hWall); lineTo(cx - tileW * 0.34f, cy - 4f - hWall); close()
                    }
                    val rightW = Path().apply {
                        moveTo(cx + tileW * 0.34f, cy - 4f); lineTo(cx, cy + tileH * 0.3f)
                        lineTo(cx, cy + tileH * 0.3f - hWall); lineTo(cx + tileW * 0.34f, cy - 4f - hWall); close()
                    }
                    val roof = Path().apply {
                        moveTo(cx, cy - tileH * 0.45f - hWall); lineTo(cx + tileW * 0.38f, cy - 4f - hWall)
                        lineTo(cx, cy + tileH * 0.3f - hWall); lineTo(cx - tileW * 0.38f, cy - 4f - hWall); close()
                    }
                    drawPath(leftW, Color(0xFFCBD5E1))
                    drawPath(rightW, Color(0xFF94A3B8))
                    drawPath(roof, Color(t.type.roofColor))
                }

                // Отрисовка СИМА и ПЛАМБОБА
                if (t.x == s.gridX && t.y == s.gridY) {
                    // Тень под ногами
                    drawOval(Color(0x66000000), Offset(cx - 16f, cy - 6f), androidx.compose.ui.geometry.Size(32f, 14f))

                    if (simStanding != null) {
                        drawImage(
                            image = simStanding,
                            dstOffset = IntOffset((cx - 24f).toInt(), (cy - 68f).toInt()),
                            dstSize = IntSize(48, 72),
                            filterQuality = FilterQuality.None
                        )
                    } else {
                        drawCircle(Color(0xFF2563EB), 10f, Offset(cx, cy - 22f))
                        drawCircle(Color(0xFFFDE68A), 7f, Offset(cx, cy - 38f))
                    }

                    // Фирменный зелёный ромб (Пламбоб) над головой
                    val py = cy - 86f
                    val plumbob = Path().apply {
                        moveTo(cx, py - 14f)
                        lineTo(cx + 8f, py)
                        lineTo(cx, py + 14f)
                        lineTo(cx - 8f, py)
                        close()
                    }
                    drawPath(plumbob, SimsGreenPlumbob)
                    drawPath(plumbob, Color.White, style = Stroke(1.5f))
                }
            }
        }

        // 2. ВЕРХНИЙ ЛЕВЫЙ УГОЛ: Очередь действий (как в оригинале!)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            actionQueue.forEach { act ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(SimsBluePanel, RoundedCornerShape(8.dp))
                        .border(1.5.dp, SimsBlueBorder, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(act.take(4), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. ВЕРХНИЙ ПРАВЫЙ УГОЛ: Плашка времени, дня и Симолеонов (§)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .background(SimsBluePanel, RoundedCornerShape(10.dp))
                .border(1.5.dp, SimsBlueBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
        }

        // 4. НИЖНИЙ ЛЕВЫЙ УГОЛ: Портрет сима + Сегментированные шкалы J2ME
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
                contentAlignment = Alignment.Center
            ) {
                if (simPortrait != null) {
                    Image(
                        bitmap = simPortrait,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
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

        // 5. НИЖНИЙ ПРАВЫЙ УГОЛ: Кнопки управления в стиле Sims 3 Mobile
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            J2meHudButton("Лавка") {
                eng.moveTo(4, 1)
                activeModal = if (activeModal == "SHOP") null else "SHOP"
            }
            J2meHudButton("Дом") {
                eng.moveTo(1, 1)
                triggerAction("Дом")
            }
            J2meHudButton("Работа") {
                eng.moveTo(4, 4)
                triggerAction("Раб")
            }
            Button(
                onClick = { triggerAction(tile.type.shortTag.ifEmpty { "ОК" }) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.5.dp, Color(0xFF86EFAC), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = tile.type.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Всплывающее окно магазина поверх карты (как диалог в J2ME)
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
                        Text(
                            text = "✕",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { activeModal = null }.padding(4.dp)
                        )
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
                        .background(
                            if (i <= activeSegments) segColor else Color(0xFF1E3A5F),
                            RoundedCornerShape(1.dp)
                        )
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
            .background(
                Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))),
                RoundedCornerShape(8.dp)
            )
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
