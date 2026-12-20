package com.simtown.remake

import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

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

val SimsBluePanel = Color(0xE8102C52)
val SimsBlueBorder = Color(0xFF4BA3E3)
val SimsGreenPlumbob = Color(0xFF39D353)

enum class SimTrait(val title: String, val bonusNote: String) {
    WORKAHOLIC("Трудоголик", "+25 § за смену в офисе"),
    COOK("Кулинар", "+15 к сытости дома"),
    PARTY("Душа компании", "+15 к досугу в парке"),
    FRUGAL("Бережливый", "Скидка 5 § на закупку в лавке")
}

@Composable
fun Sims3J2meRemake() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("simtown_save_v6", Context.MODE_PRIVATE) }

    var screen by remember { mutableStateOf("MENU") }
    var appearance by remember {
        mutableStateOf(
            SimAppearance(
                name = prefs.getString("sim_name", "Алекс") ?: "Алекс",
                gender = if (prefs.getString("sim_gender", "MALE") == "FEMALE") SimGender.FEMALE else SimGender.MALE,
                hairIndex = prefs.getInt("sim_hair", 1),
                skinTint = prefs.getLong("sim_skin", 0xFFF3C69F)
            )
        )
    }
    var selectedTrait by remember {
        val saved = prefs.getString("sim_trait", SimTrait.WORKAHOLIC.name) ?: SimTrait.WORKAHOLIC.name
        mutableStateOf(SimTrait.entries.firstOrNull { it.name == saved } ?: SimTrait.WORKAHOLIC)
    }
    var musicOn by remember { mutableStateOf(false) }

    LaunchedEffect(musicOn) {
        JarAssets.setMenuMusicEnabled(ctx, musicOn)
    }

    val splashBg = remember { JarAssets.loadBitmap(ctx, "splash_bg_01.png") }
    val titleLogo = remember {
        JarAssets.loadBitmap(ctx, "title_sims3.png") ?: JarAssets.loadBitmap(ctx, "splash_sims3.png")
    }

    fun saveAppearance() {
        prefs.edit()
            .putString("sim_name", appearance.name)
            .putString("sim_gender", appearance.gender.name)
            .putInt("sim_hair", appearance.hairIndex)
            .putLong("sim_skin", appearance.skinTint)
            .putString("sim_trait", selectedTrait.name)
            .apply()
    }

    if (screen == "MENU") {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D254C)), contentAlignment = Alignment.Center) {
            splashBg?.let {
                Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.None)
            }
            Box(modifier = Modifier.fillMaxSize().background(Color(0x66061326)))
            Column(
                modifier = Modifier
                    .width(280.dp)
                    .background(SimsBluePanel, RoundedCornerShape(12.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                titleLogo?.let {
                    Image(bitmap = it, contentDescription = "The Sims 3", modifier = Modifier.height(54.dp), filterQuality = FilterQuality.None)
                }
                J2meMenuButton("Продолжить игру") { JarAssets.playSelectSound(ctx); screen = "GAME" }
                J2meMenuButton("Создать сима (CAS)") { JarAssets.playSelectSound(ctx); screen = "CAS" }
                J2meMenuButton("Новая игра") {
                    JarAssets.playSelectSound(ctx)
                    prefs.edit().clear().apply()
                    screen = "CAS"
                }
            }
        }
        return
    }

    if (screen == "CAS") {
        val portrait = remember(appearance.gender) { SimCharacterAgent.loadCasPortrait(ctx, appearance) }
        val hair = remember(appearance.gender, appearance.hairIndex) { SimCharacterAgent.loadHairOverlay(ctx, appearance) }
        val skinPalette = listOf(0xFFFBE0C4, 0xFFF3C69F, 0xFFD99B66, 0xFF8D5524)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B2242), Color(0xFF163D6B))))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .background(SimsBluePanel, RoundedCornerShape(14.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("СОЗДАНИЕ ПЕРСОНАЖА (CAS)", color = Color(0xFF93C5FD), fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("✕", color = Color.White, modifier = Modifier.clickable { screen = "GAME" })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier
                            .width(160.dp)
                            .background(Color(0x8808172E), RoundedCornerShape(12.dp))
                            .border(1.5.dp, SimsBlueBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color(appearance.skinTint))
                                .border(2.dp, SimsGreenPlumbob, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            portrait?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(64.dp), filterQuality = FilterQuality.None) }
                            hair?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(64.dp), filterQuality = FilterQuality.None) }
                        }
                        Text(appearance.name.ifBlank { "Сим" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(selectedTrait.bonusNote, color = Color(0xFF4ADE80), fontSize = 10.sp)
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = appearance.name,
                            onValueChange = { if (it.length <= 14) appearance = appearance.copy(name = it) },
                            singleLine = true,
                            label = { Text("Имя сима", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Пол:", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(68.dp))
                            SimGender.entries.forEach { g ->
                                SmallTagBtn(if (appearance.gender == g) "✓ ${g.label}" else g.label) {
                                    JarAssets.playSelectSound(ctx); appearance = appearance.copy(gender = g)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Причёска:", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(68.dp))
                            SmallTagBtn("◀") {
                                JarAssets.playSelectSound(ctx)
                                appearance = appearance.copy(hairIndex = if (appearance.hairIndex <= 1) 4 else appearance.hairIndex - 1)
                            }
                            Text("Стиль #${appearance.hairIndex}", color = Color(0xFFBAE6FD), fontSize = 12.sp)
                            SmallTagBtn("▶") {
                                JarAssets.playSelectSound(ctx)
                                appearance = appearance.copy(hairIndex = if (appearance.hairIndex >= 4) 1 else appearance.hairIndex + 1)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Кожа:", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(68.dp))
                            skinPalette.forEach { tone ->
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(tone))
                                        .border(if (appearance.skinTint == tone) 2.dp else 1.dp, if (appearance.skinTint == tone) SimsGreenPlumbob else Color.White, CircleShape)
                                        .clickable { appearance = appearance.copy(skinTint = tone) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Черта:", color = Color.White, fontSize = 12.sp, modifier = Modifier.width(68.dp))
                            SimTrait.entries.forEach { tr ->
                                SmallTagBtn(if (selectedTrait == tr) "★ ${tr.title}" else tr.title) {
                                    JarAssets.playSelectSound(ctx); selectedTrait = tr
                                }
                            }
                        }
                    }
                }
                J2meMenuButton("ПРИНЯТЬ И В ГОРОД ▶") {
                    JarAssets.playSelectSound(ctx); saveAppearance(); screen = "GAME"
                }
            }
        }
        return
    }

    val eng = remember { GameEngine() }
    val s = eng.sim
    val tile = eng.currentTile()

    var activeModal by remember { mutableStateOf<String?>(null) }
    var actionQueue by remember { mutableStateOf(listOf<String>()) }
    var zoom by remember { mutableStateOf(1.55f) }
    var lifetimePoints by remember { mutableStateOf(prefs.getInt("lp", 0)) }
    val jarPhrases = remember { J2meTextAuditSubagent.loadCleanPhrases(ctx) }
    var wishes by remember { mutableStateOf(WishSystem.rollWishes(selectedTrait, jarPhrases)) }

    val animX by animateFloatAsState(s.gridX.toFloat(), tween(360, easing = FastOutSlowInEasing), label = "simX")
    val animY by animateFloatAsState(s.gridY.toFloat(), tween(360, easing = FastOutSlowInEasing), label = "simY")
    val simPortrait = remember(appearance.gender) { SimCharacterAgent.loadCasPortrait(ctx, appearance) }

    LaunchedEffect(Unit) {
        val savedMoney = prefs.getInt("simoleons", -1)
        eng.sim = eng.sim.copy(
            name = appearance.name.ifBlank { "Алекс" },
            simoleons = if (savedMoney >= 0) savedMoney else 850,
            day = prefs.getInt("day", 1),
            hour = prefs.getInt("hour", 8),
            minute = prefs.getInt("minute", 0)
        )
    }

    LaunchedEffect(s.simoleons, s.day, s.hour, s.minute, lifetimePoints) {
        prefs.edit()
            .putInt("simoleons", s.simoleons)
            .putInt("day", s.day)
            .putInt("hour", s.hour)
            .putInt("minute", s.minute)
            .putInt("lp", lifetimePoints)
            .apply()
    }

    fun claimWishIfMatched(usedEat: Boolean = false, usedShopSale: Boolean = false) {
        val curType = eng.currentTile().type
        val matched = wishes.filter { w ->
            (w.targetTile != null && w.targetTile == curType) || (w.requiresEat && usedEat) || (w.requiresShopSale && usedShopSale)
        }
        if (matched.isNotEmpty()) {
            val bonusMoney = matched.sumOf { it.rewardSimoleons }
            val bonusLp = matched.sumOf { it.rewardLp }
            lifetimePoints += bonusLp
            eng.sim = eng.sim.copy(simoleons = eng.sim.simoleons + bonusMoney, statusLog = "Желание! +$bonusMoney §, +$bonusLp LP")
            wishes = WishSystem.rollWishes(selectedTrait, jarPhrases)
        }
    }

    fun pushAction(label: String) {
        JarAssets.playSelectSound(ctx)
        actionQueue = (actionQueue + label).takeLast(3)
        val officeBonus = if (selectedTrait == SimTrait.WORKAHOLIC && tile.type == TileType.OFFICE) 25 else 0
        val parkBonus = if (selectedTrait == SimTrait.PARTY && tile.type == TileType.PARK) 15 else 0
        eng.action(officeBonus = officeBonus, parkBonusFun = parkBonus)
        claimWishIfMatched(usedShopSale = tile.type == TileType.SHOP)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF153B61), Color(0xFF1B4D2B))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val baseTileW = 132f * zoom
        val baseTileH = 66f * zoom

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(zoom) {
                    detectTapGestures { tap ->
                        val ox = size.width / 2f
                        val oy = size.height * 0.16f
                        eng.mapTiles.minByOrNull { t ->
                            val cx = ox + (t.x - t.y) * (baseTileW / 2f)
                            val cy = oy + (t.x + t.y) * (baseTileH / 2f)
                            abs(tap.x - cx) + abs(tap.y - cy) * 1.35f
                        }?.let {
                            JarAssets.playSelectSound(ctx)
                            eng.moveTo(it.x, it.y)
                            actionQueue = (actionQueue + it.type.shortTag.ifEmpty { "Идти" }).takeLast(3)
                        }
                    }
                }
        ) {
            val ox = size.width / 2f
            val oy = size.height * 0.16f

            eng.mapTiles.sortedBy { it.x + it.y }.forEach { t ->
                val cx = ox + (t.x - t.y) * (baseTileW / 2f)
                val cy = oy + (t.x + t.y) * (baseTileH / 2f)

                val ground = Path().apply {
                    moveTo(cx, cy - baseTileH / 2f); lineTo(cx + baseTileW / 2f, cy)
                    lineTo(cx, cy + baseTileH / 2f); lineTo(cx - baseTileW / 2f, cy); close()
                }
                drawPath(ground, Color(t.type.baseColor))
                drawPath(ground, Color(0x44000000), style = Stroke(2f))

                if (t.type == TileType.PARK) {
                    drawRect(Color(0xFF5C4033), Offset(cx - 4f, cy - 20f), Size(8f, 16f))
                    drawCircle(Color(0xFF15803D), 14f * zoom * 0.7f, Offset(cx, cy - 25f))
                }
                if (t.x == 2 && t.y == 5) {
                    drawOval(Color(0xFF0284C7), Offset(cx - 22f, cy - 11f), Size(44f, 22f))
                    drawOval(Color(0xFF7DD3FC), Offset(cx - 12f, cy - 6f), Size(24f, 12f))
                    drawCircle(Color(0xFFE0F2FE), 6f, Offset(cx, cy - 14f))
                }

                if (t.type in listOf(TileType.HOME, TileType.SHOP, TileType.OFFICE)) {
                    val hWall = 32f * zoom
                    val leftW = Path().apply {
                        moveTo(cx - baseTileW * 0.30f, cy - 2f); lineTo(cx, cy + baseTileH * 0.24f)
                        lineTo(cx, cy + baseTileH * 0.24f - hWall); lineTo(cx - baseTileW * 0.30f, cy - 2f - hWall); close()
                    }
                    val rightW = Path().apply {
                        moveTo(cx + baseTileW * 0.30f, cy - 2f); lineTo(cx, cy + baseTileH * 0.24f)
                        lineTo(cx, cy + baseTileH * 0.24f - hWall); lineTo(cx + baseTileW * 0.30f, cy - 2f - hWall); close()
                    }
                    val roof = Path().apply {
                        moveTo(cx, cy - baseTileH * 0.42f - hWall); lineTo(cx + baseTileW * 0.34f, cy - 2f - hWall)
                        lineTo(cx, cy + baseTileH * 0.24f - hWall); lineTo(cx - baseTileW * 0.34f, cy - 2f - hWall); close()
                    }
                    drawPath(leftW, Color(0xFFE2E8F0)); drawPath(rightW, Color(0xFF94A3B8))
                    drawRect(Color(0xFFFEF08A), Offset(cx - baseTileW * 0.16f, cy - hWall * 0.55f), Size(7f * zoom, 7f * zoom))
                    drawPath(roof, Color(t.type.roofColor)); drawPath(roof, Color(0x66000000), style = Stroke(2f))
                }
            }

            val scx = ox + (animX - animY) * (baseTileW / 2f)
            val scy = oy + (animX + animY) * (baseTileH / 2f)
            val walkBounce = abs(sin((animX + animY) * Math.PI)).toFloat() * 5f

            drawOval(Color(0x66000000), Offset(scx - 14f, scy - 5f), Size(28f, 12f))
            val outfitColor = if (appearance.gender == SimGender.MALE) Color(0xFF2563EB) else Color(0xFFDB2777)
            drawRect(outfitColor, Offset(scx - 7f, scy - 24f - walkBounce), Size(14f, 18f))
            drawCircle(Color(appearance.skinTint), 7f, Offset(scx, scy - 31f - walkBounce))

            val py = scy - 56f - walkBounce
            val plumbob = Path().apply {
                moveTo(scx, py - 12f); lineTo(scx + 7f, py); lineTo(scx, py + 12f); lineTo(scx - 7f, py); close()
            }
            drawPath(plumbob, SimsGreenPlumbob); drawPath(plumbob, Color.White, style = Stroke(1.5f))
        }

        Column(modifier = Modifier.align(Alignment.TopStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                actionQueue.forEach { act ->
                    val (badge, accent) = when {
                        act.contains("Еда") -> "🍽" to Color(0xFF22C55E)
                        act.contains("Дом") -> "🏠" to Color(0xFFF97316)
                        act.contains("SHOP") || act.contains("Лав") -> "🛒" to Color(0xFFEAB308)
                        act.contains("Раб") -> "💼" to Color(0xFF38BDF8)
                        else -> "👣" to Color(0xFF93C5FD)
                    }
                    Box(
                        modifier = Modifier.size(40.dp).background(SimsBluePanel, RoundedCornerShape(8.dp)).border(1.5.dp, accent, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(badge, fontSize = 12.sp)
                            Text(act.take(3), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Box(modifier = Modifier.background(SimsBluePanel, RoundedCornerShape(6.dp)).border(1.dp, SimsBlueBorder, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                Column {
                    Text("${tile.type.title} • ${s.statusLog}", color = Color(0xFFBAE6FD), fontSize = 10.sp, maxLines = 1)
                    wishes.firstOrNull()?.let { w ->
                        Text("Желание: ${w.title} (+${w.rewardSimoleons}§)", color = Color(0xFFFDE047), fontSize = 9.sp, maxLines = 1)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).background(SimsBluePanel, RoundedCornerShape(10.dp)).border(1.5.dp, SimsBlueBorder, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Дн.${s.day} %02d:%02d".format(s.hour, s.minute), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("${s.simoleons} §", color = Color(0xFF4ADE80), fontWeight = FontWeight.Black, fontSize = 13.sp)
            Text("${lifetimePoints}LP", color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            SmallTagBtn(if (musicOn) "♪" else "🔇") { musicOn = !musicOn }
            SmallTagBtn("-") { zoom = (zoom - 0.2f).coerceAtLeast(0.9f) }
            SmallTagBtn("+") { zoom = (zoom + 0.2f).coerceAtMost(2.0f) }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).background(SimsBluePanel, RoundedCornerShape(12.dp)).border(1.5.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(appearance.skinTint)).border(2.dp, SimsGreenPlumbob, CircleShape).clickable { screen = "CAS" },
                contentAlignment = Alignment.Center
            ) {
                simPortrait?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(40.dp), filterQuality = FilterQuality.None) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.width(126.dp)) {
                Text("${appearance.name} • ${selectedTrait.title}", color = Color(0xFF93C5FD), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                SegmentedNeedBar("Еда", s.hunger)
                SegmentedNeedBar("Сон", s.energy)
                SegmentedNeedBar("Фан", s.funLevel)
                SegmentedNeedBar("Душ", s.hygiene)
            }
        }

        Row(modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            J2meHudButton("Сим") { JarAssets.playSelectSound(ctx); screen = "CAS" }
            J2meHudButton("Лавка") { JarAssets.playSelectSound(ctx); eng.moveTo(5, 1); activeModal = if (activeModal == "SHOP") null else "SHOP" }
            J2meHudButton("Дом") { JarAssets.playSelectSound(ctx); eng.moveTo(1, 1); activeModal = if (activeModal == "HOME") null else "HOME" }
            J2meHudButton("Работа") { eng.moveTo(5, 5); pushAction("Раб") }
            Button(
                onClick = { pushAction(tile.type.shortTag.ifEmpty { "ОК" }) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.5.dp, Color(0xFF86EFAC), RoundedCornerShape(10.dp))
            ) {
                Text(tile.type.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (activeModal == "HOME") {
            Box(modifier = Modifier.align(Alignment.Center).width(340.dp).background(SimsBluePanel, RoundedCornerShape(12.dp)).border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ДОМ СИМА", color = Color(0xFF93C5FD), fontWeight = FontWeight.Black)
                        Text("✕", color = Color.White, modifier = Modifier.clickable { activeModal = null })
                    }
                    J2meMenuButton("Поесть") {
                        JarAssets.playSelectSound(ctx)
                        eng.eat(bonusHunger = if (selectedTrait == SimTrait.COOK) 15 else 0)
                        claimWishIfMatched(usedEat = true)
                        actionQueue = (actionQueue + "Еда").takeLast(3)
                        activeModal = null
                    }
                    J2meMenuButton("Выспаться и душ") { pushAction("Дом"); activeModal = null }
                }
            }
        }

        if (activeModal == "SHOP") {
            Box(modifier = Modifier.align(Alignment.Center).width(420.dp).background(SimsBluePanel, RoundedCornerShape(12.dp)).border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("ВИТРИНА МАГАЗИНА", color = Color(0xFFFBBF24), fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("✕", color = Color.White, modifier = Modifier.clickable { activeModal = null })
                    }
                    eng.shopInventory.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0x660A192F), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${item.name} (${item.stock}шт) • ${item.sellPrice}§", color = Color.White, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SmallTagBtn("-5") { eng.changePrice(item.id, -5) }
                                SmallTagBtn("+5") { eng.changePrice(item.id, 5) }
                                SmallTagBtn("+Товар") { eng.buyStock(item.id, discount = if (selectedTrait == SimTrait.FRUGAL) 5 else 0) }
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
    val segColor = when { value >= 60 -> Color(0xFF4ADE80); value >= 30 -> Color(0xFFFACC15); else -> Color(0xFFF87171) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color(0xFFBAE6FD), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            for (i in 1..10) {
                Box(modifier = Modifier.weight(1f).height(7.dp).background(if (i <= activeSegments) segColor else Color(0xFF1E3A5F), RoundedCornerShape(1.dp)))
            }
        }
    }
}

@Composable
fun J2meMenuButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))), RoundedCornerShape(8.dp)).border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(8.dp)).clickable { onClick() }.padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
}

@Composable
fun J2meHudButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.background(SimsBluePanel, RoundedCornerShape(10.dp)).border(1.5.dp, SimsBlueBorder, RoundedCornerShape(10.dp)).clickable { onClick() }.padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
}

@Composable
fun SmallTagBtn(text: String, onClick: () -> Unit) {
    Box(modifier = Modifier.background(Color(0xFF1D4ED8), RoundedCornerShape(4.dp)).clickable { onClick() }.padding(horizontal = 6.dp, vertical = 2.dp)) {
        Text(text, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
