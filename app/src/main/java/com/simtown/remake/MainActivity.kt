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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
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
    val prefs = remember { ctx.getSharedPreferences("simtown_save_v9", Context.MODE_PRIVATE) }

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
    var archetype by remember { mutableStateOf("Мастер на все руки") }
    var hairColor by remember { mutableStateOf(Color(0xFFD97706)) }
    var outfitColor by remember { mutableStateOf(Color(0xFF2563EB)) }
    var selectedQualities by remember { mutableStateOf(setOf("Дружелюбие", "Гений")) }
    var musicOn by remember { mutableStateOf(false) }

    LaunchedEffect(musicOn) { JarAssets.setMenuMusicEnabled(ctx, musicOn) }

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
        val skinPalette = listOf(0xFFFBE0C4, 0xFFF3C69F, 0xFFD99B66, 0xFF8D5524, 0xFF4ADE80)
        val archetypes = listOf("Мастер на все руки", "Славный парень", "Карьерист", "Гуляка")
        val qualities = listOf("Дружелюбие", "Гений", "Активность", "Чистюля", "Непоседа")
        val hairColors = listOf(Color(0xFF1F2937), Color(0xFFD97706), Color(0xFFEAB308), Color(0xFF9333EA), Color(0xFFDC2626))
        val outfitColors = listOf(Color(0xFF2563EB), Color(0xFF16A34A), Color(0xFFDB2777), Color(0xFFEAB308))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B2242), Color(0xFF163D6B))))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .background(SimsBluePanel, RoundedCornerShape(14.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("CAS • ХАРАКТЕР И КАЧЕСТВА", color = Color(0xFF93C5FD), fontWeight = FontWeight.Black, fontSize = 14.sp)
                    Text("✕", color = Color.White, modifier = Modifier.clickable { screen = "GAME" })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.width(156.dp).background(Color(0x8808172E), RoundedCornerShape(12.dp)).border(1.5.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(72.dp).clip(CircleShape).background(Color(appearance.skinTint)).border(2.dp, SimsGreenPlumbob, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            portrait?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(56.dp), filterQuality = FilterQuality.None) }
                            hair?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(52.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(hairColor.copy(alpha = 0.45f)), filterQuality = FilterQuality.None) }
                        }
                        Text(appearance.name.ifBlank { "Сим" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(archetype, color = Color(0xFFFDE047), fontSize = 10.sp)
                        Box(modifier = Modifier.width(42.dp).height(10.dp).background(outfitColor, RoundedCornerShape(3.dp)))
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = appearance.name,
                            onValueChange = { if (it.length <= 14) appearance = appearance.copy(name = it) },
                            singleLine = true,
                            label = { Text("Имя сима", fontSize = 10.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            SimGender.entries.forEach { g ->
                                SmallTagBtn(if (appearance.gender == g) "✓ ${g.label}" else g.label) {
                                    appearance = appearance.copy(gender = g)
                                }
                            }
                            SmallTagBtn("Причёска #${appearance.hairIndex}") {
                                appearance = appearance.copy(hairIndex = if (appearance.hairIndex >= 4) 1 else appearance.hairIndex + 1)
                            }
                            skinPalette.forEach { tone ->
                                Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(Color(tone)).border(1.dp, Color.White, CircleShape).clickable { appearance = appearance.copy(skinTint = tone) })
                            }
                            hairColors.forEach { hc ->
                                Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(hc).border(1.dp, Color(0xFFFDE047), CircleShape).clickable { hairColor = hc })
                            }
                            outfitColors.forEach { oc ->
                                Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(oc).border(1.dp, Color.White, CircleShape).clickable { outfitColor = oc })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            archetypes.forEach { arch ->
                                SmallTagBtn(if (archetype == arch) "★ $arch" else arch) { archetype = arch }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            qualities.forEach { q ->
                                val active = q in selectedQualities
                                SmallTagBtn(if (active) "✓ $q" else q) {
                                    selectedQualities = if (active) selectedQualities - q else (selectedQualities + q).toList().takeLast(3).toSet()
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            SimTrait.entries.forEach { tr ->
                                SmallTagBtn(if (selectedTrait == tr) "★ ${tr.title}" else tr.title) { selectedTrait = tr }
                            }
                        }
                    }
                }
                J2meMenuButton("ПРИНЯТЬ И НАЧАТЬ ▶") {
                    JarAssets.playSelectSound(ctx); saveAppearance(); screen = "GAME"
                }
            }
        }
        return
    }

    val eng = remember { GameEngine() }
    val world = remember { J2meWorldEngine() }
    val s = eng.sim
    val activeLm = eng.activeLandmark

    var inInterior by remember { mutableStateOf(true) }
    var selectedObject by remember { mutableStateOf<RoomObject?>(null) }
    var hoveredNeighbor by remember { mutableStateOf<NeighborHouse?>(null) }
    var activeModal by remember { mutableStateOf<String?>(null) }
    var actionQueue by remember { mutableStateOf(listOf<String>()) }
    var zoom by remember { mutableStateOf(1.55f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var carTick by remember { mutableStateOf(0) }
    var lifetimePoints by remember { mutableStateOf(prefs.getInt("lp", 0)) }
    val jarPhrases = remember { J2meTextAuditSubagent.loadCleanPhrases(ctx) }
    var wishes by remember { mutableStateOf(WishSystem.rollWishes(selectedTrait, jarPhrases)) }
    var showWishPopup by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(900)
            carTick = (carTick + 1) % 8
        }
    }

    val animX by animateFloatAsState(s.gridX.toFloat(), tween(360, easing = FastOutSlowInEasing), label = "simX")
    val animY by animateFloatAsState(s.gridY.toFloat(), tween(360, easing = FastOutSlowInEasing), label = "simY")
    val simPortrait = remember(appearance.gender) { SimCharacterAgent.loadCasPortrait(ctx, appearance) }
    val simMarker = remember { SpriteAtlasSubagent.cropCell(ctx, "macromap_sims.png", 0, 0) }
    val carSprite = remember { SpriteAtlasSubagent.cropCell(ctx, "macromap_cars.png", 0, 0) }
    val houseSprites = remember {
        MacroMapAgent.landmarks.associate { lm ->
            lm.id to SpriteAtlasSubagent.cropCell(ctx, "macromap_houses.png", lm.atlasCol, lm.atlasRow)
        }
    }
    val roomSprites = remember {
        mapOf(
            "bed" to JarAssets.loadBitmap(ctx, "home_objects_02.png"),
            "fridge" to JarAssets.loadBitmap(ctx, "home_objects.png"),
            "stove" to JarAssets.loadBitmap(ctx, "home_objects_03.png"),
            "tv" to JarAssets.loadBitmap(ctx, "home_objects_04.png"),
            "shower" to JarAssets.loadBitmap(ctx, "home_objects_03.png"),
            "toilet" to JarAssets.loadBitmap(ctx, "home_objects.png"),
            "door" to JarAssets.loadBitmap(ctx, "home_object_door_01.png")
        )
    }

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
            showWishPopup = true
        }
    }

    fun openLandmark(id: String) {
        JarAssets.playSelectSound(ctx)
        eng.moveToLandmark(id)
        val lm = MacroMapAgent.landmarks.firstOrNull { it.id == id } ?: return
        actionQueue = (actionQueue + lm.shortTag).takeLast(3)
        hoveredNeighbor = HouseInteriorAgent.neighbors.firstOrNull { it.x == lm.x && it.y == lm.y }
        if (id == "home") {
            inInterior = true
            activeModal = null
        } else {
            inInterior = false
            activeModal = when (lm.category) {
                DistrictCategory.SHOP -> "SHOP"
                DistrictCategory.CAREER -> "CAREER"
                DistrictCategory.VENUE, DistrictCategory.PARK -> "CITY"
                DistrictCategory.HOME -> null
            }
        }
    }

    fun runObjectAction(obj: RoomObject, act: String) {
        JarAssets.playSelectSound(ctx)
        actionQueue = (actionQueue + act.take(4)).takeLast(3)
        when (obj.id) {
            "fridge", "stove" -> {
                eng.eat(bonusHunger = if (selectedTrait == SimTrait.COOK) 15 else 0)
                claimWishIfMatched(usedEat = true)
            }
            "bed" -> {
                if (act == "Спать") eng.sleepUntilMorning()
                else eng.sim = eng.sim.copy(energy = (s.energy + 25).coerceAtMost(100), statusLog = "Вздремнул на кровати")
            }
            "shower" -> eng.sim = eng.sim.copy(hygiene = 100, funLevel = (s.funLevel + 8).coerceAtMost(100), statusLog = "Принял душ")
            "toilet" -> eng.sim = eng.sim.copy(hygiene = (s.hygiene + 15).coerceAtMost(100), statusLog = "Санузел")
            "tv" -> eng.sim = eng.sim.copy(funLevel = (s.funLevel + 28).coerceAtMost(100), statusLog = "$act у ТВ")
            "door" -> {
                if (act == "Карта города") inInterior = false
                else openLandmark("shop")
            }
        }
        selectedObject = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF153B61), Color(0xFF1B4D2B))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (inInterior) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 46.dp, vertical = 44.dp)
            ) {
                val boxW = maxWidth
                val boxH = maxHeight
                val placing = world.placementItem

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(placing) {
                            if (placing != null) {
                                detectTapGestures { tap ->
                                    val xf = (tap.x / size.width.coerceAtLeast(1)).coerceIn(0.15f, 0.85f)
                                    val yf = (tap.y / size.height.coerceAtLeast(1)).coerceIn(0.22f, 0.80f)
                                    if (world.placePendingFurniture(xf, yf)) {
                                        JarAssets.playSelectSound(ctx)
                                        actionQueue = (actionQueue + "Пост").takeLast(3)
                                    }
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    drawRect(Color(0xFF0E241B), Offset.Zero, Size(w, h))

                    // Изометрический контур дома (3 комнаты)
                    val cx = w * 0.50f
                    val cy = h * 0.16f
                    val isoW = w * 0.36f
                    val isoH = h * 0.34f

                    val floorPath = Path().apply {
                        moveTo(cx, cy)
                        lineTo(cx + isoW, cy + isoH)
                        lineTo(cx, cy + isoH * 2f)
                        lineTo(cx - isoW, cy + isoH)
                        close()
                    }
                    drawPath(floorPath, Color(0xFF2B4C65))
                    drawPath(floorPath, Color(0xFF7DD3FC), style = Stroke(3f))

                    // Перегородки комнат
                    drawLine(Color(0xFF94A3B8), Offset(cx, cy + isoH * 0.65f), Offset(cx, cy + isoH * 2f), 2.5f)
                    drawLine(Color(0xFF94A3B8), Offset(cx - isoW * 0.55f, cy + isoH * 0.55f), Offset(cx + isoW * 0.55f, cy + isoH * 1.45f), 2.5f)

                    // Спрайты размещённой мебели
                    world.placedFurniture.forEach { f ->
                        val fx = w * f.xFrac
                        val fy = h * f.yFrac
                        val bmp = roomSprites[f.itemId.substringBefore("_")]
                            ?: when {
                                f.itemId.startsWith("bed") -> roomSprites["bed"]
                                f.itemId.startsWith("fridge") -> roomSprites["fridge"]
                                f.itemId.startsWith("shower") -> roomSprites["shower"]
                                else -> roomSprites["tv"]
                            }
                        if (bmp != null) {
                            drawImage(
                                bmp,
                                dstOffset = IntOffset((fx - 26f).roundToInt(), (fy - 26f).roundToInt()),
                                dstSize = IntSize(52, 52),
                                filterQuality = FilterQuality.None
                            )
                        } else {
                            drawCircle(Color(0xFF38BDF8), 16f, Offset(fx, fy))
                        }
                    }

                    // Сим + пламбоб
                    val simX = w * 0.50f
                    val simY = h * 0.54f
                    drawCircle(Color(0xFF000000).copy(alpha = 0.35f), 14f, Offset(simX, simY + 12f))
                    drawCircle(outfitColor, 15f, Offset(simX, simY))
                    drawCircle(Color(appearance.skinTint), 10f, Offset(simX, simY - 12f))
                    val pb = Path().apply {
                        moveTo(simX, simY - 34f)
                        lineTo(simX + 8f, simY - 27f)
                        lineTo(simX, simY - 20f)
                        lineTo(simX - 8f, simY - 27f)
                        close()
                    }
                    drawPath(pb, SimsGreenPlumbob)
                }

                if (placing != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .background(Color(0xDD1D4ED8), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFFDE047), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Тапни по комнате, чтобы поставить: ${placing.name}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Компактная док-панель объектов снизу (вместо каскада по центру)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .horizontalScroll(rememberScrollState())
                        .background(SimsBluePanel, RoundedCornerShape(10.dp))
                        .border(1.dp, SimsBlueBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HouseInteriorAgent.objects.forEach { obj ->
                        val active = selectedObject?.id == obj.id
                        Box(
                            modifier = Modifier
                                .background(if (active) Color(0xFF2563EB) else Color(0x660B1E38), RoundedCornerShape(6.dp))
                                .border(1.dp, if (active) SimsGreenPlumbob else SimsBlueBorder, RoundedCornerShape(6.dp))
                                .clickable { JarAssets.playSelectSound(ctx); selectedObject = obj }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(obj.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                selectedObject?.let { obj ->
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(230.dp)
                            .background(SimsBluePanel, RoundedCornerShape(10.dp))
                            .border(2.dp, SimsBlueBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(obj.title, color = Color(0xFF93C5FD), fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("✕", color = Color.White, modifier = Modifier.clickable { selectedObject = null })
                        }
                        obj.actions.forEach { act ->
                            J2meMenuButton(act) { runObjectAction(obj, act) }
                        }
                    }
                }
            }
        } else {
            inInterior = false
            activeModal = when (lm.category) {
                DistrictCategory.SHOP -> "SHOP"
                DistrictCategory.CAREER -> "CAREER"
                DistrictCategory.VENUE, DistrictCategory.PARK -> "CITY"
                DistrictCategory.HOME -> null
            }
        }
    }

    fun runObjectAction(obj: RoomObject, act: String) {
        JarAssets.playSelectSound(ctx)
        actionQueue = (actionQueue + act.take(4)).takeLast(3)
        when (obj.id) {
            "fridge", "stove" -> {
                eng.eat(bonusHunger = if (selectedTrait == SimTrait.COOK) 15 else 0)
                claimWishIfMatched(usedEat = true)
            }
            "bed" -> {
                if (act == "Спать") eng.sleepUntilMorning()
                else eng.sim = eng.sim.copy(energy = (s.energy + 25).coerceAtMost(100), statusLog = "Вздремнул на кровати")
            }
            "shower" -> eng.sim = eng.sim.copy(hygiene = 100, funLevel = (s.funLevel + 8).coerceAtMost(100), statusLog = "Принял душ")
            "toilet" -> eng.sim = eng.sim.copy(hygiene = (s.hygiene + 15).coerceAtMost(100), statusLog = "Санузел")
            "tv" -> eng.sim = eng.sim.copy(funLevel = (s.funLevel + 28).coerceAtMost(100), statusLog = "$act у ТВ")
            "door" -> {
                if (act == "Карта города") inInterior = false
                else openLandmark("shop")
            }
        }
        selectedObject = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF153B61), Color(0xFF1B4D2B))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (inInterior) {
            // Интерактивный дом с объектами как в video_2.mp4
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 52.dp, vertical = 48.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    drawRect(Color(0xFF143624), Offset.Zero, Size(w, h))
                    drawRect(Color(0xFF284B63), Offset(w * 0.10f, h * 0.14f), Size(w * 0.80f, h * 0.74f))
                    drawRect(Color(0xFF3B6978), Offset(w * 0.10f, h * 0.14f), Size(w * 0.80f, 14f))
                    drawRect(Color(0xFF204051), Offset(w * 0.10f, h * 0.14f), Size(14f, h * 0.74f))
                    drawRect(Color(0xFF1D3557), Offset(w * 0.16f, h * 0.54f), Size(w * 0.64f, h * 0.26f), style = Stroke(3f))
                    // Сим в центре дома
                    drawCircle(outfitColor, 18f, Offset(w * 0.48f, h * 0.52f))
                    drawCircle(Color(appearance.skinTint), 11f, Offset(w * 0.48f, h * 0.45f))
                    val plumbob = Path().apply {
                        moveTo(w * 0.48f, h * 0.34f); lineTo(w * 0.48f + 9f, h * 0.38f)
                        lineTo(w * 0.48f, h * 0.42f); lineTo(w * 0.48f - 9f, h * 0.38f); close()
                    }
                    drawPath(plumbob, SimsGreenPlumbob)
                }

                HouseInteriorAgent.objects.forEach { obj ->
                    val isSel = selectedObject?.id == obj.id
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = (obj.x * 520).dp, y = (obj.y * 260).dp)
                            .background(if (isSel) Color(0xFF2563EB) else SimsBluePanel, RoundedCornerShape(8.dp))
                            .border(1.5.dp, if (isSel) SimsGreenPlumbob else SimsBlueBorder, RoundedCornerShape(8.dp))
                            .clickable { JarAssets.playSelectSound(ctx); selectedObject = obj }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            roomSprites[obj.id]?.let { bmp ->
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp),
                                    contentScale = ContentScale.Fit,
                                    filterQuality = FilterQuality.None
                                )
                            }
                            Text("${obj.title} (${obj.room})", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                selectedObject?.let { obj ->
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(240.dp)
                            .background(SimsBluePanel, RoundedCornerShape(10.dp))
                            .border(2.dp, SimsBlueBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(obj.title, color = Color(0xFF93C5FD), fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("✕", color = Color.White, modifier = Modifier.clickable { selectedObject = null })
                        }
                        obj.actions.forEach { act ->
                            J2meMenuButton(act) { runObjectAction(obj, act) }
                        }
                    }
                }
            }
        } else {
            val baseTileW = 92f * zoom
            val baseTileH = 46f * zoom

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(zoom) {
                        detectDragGestures { change, dragAmount -> change.consume(); panOffset += dragAmount }
                    }
                    .pointerInput(zoom, panOffset) {
                        detectTapGestures { tap ->
                            val ox = size.width / 2f + panOffset.x
                            val oy = size.height * 0.18f + panOffset.y
                            eng.mapTiles.minByOrNull { t ->
                                val cx = ox + (t.x - t.y) * (baseTileW / 2f)
                                val cy = oy + (t.x + t.y) * (baseTileH / 2f)
                                abs(tap.x - cx) + abs(tap.y - cy) * 1.35f
                            }?.let {
                                eng.moveTo(it.x, it.y)
                                val lm = MacroMapAgent.landmarkAt(it.x, it.y)
                                hoveredNeighbor = HouseInteriorAgent.neighbors.firstOrNull { n -> abs(n.x - it.x) <= 1 && abs(n.y - it.y) <= 1 }
                                if (lm != null) openLandmark(lm.id)
                            }
                        }
                    }
            ) {
                val ox = size.width / 2f + panOffset.x
                val oy = size.height * 0.18f + panOffset.y

                eng.mapTiles.sortedBy { it.x + it.y }.forEach { t ->
                    val cx = ox + (t.x - t.y) * (baseTileW / 2f)
                    val cy = oy + (t.x + t.y) * (baseTileH / 2f)
                    val ground = Path().apply {
                        moveTo(cx, cy - baseTileH / 2f); lineTo(cx + baseTileW / 2f, cy)
                        lineTo(cx, cy + baseTileH / 2f); lineTo(cx - baseTileW / 2f, cy); close()
                    }
                    drawPath(ground, Color(t.type.baseColor))
                    drawPath(ground, Color(0x44000000), style = Stroke(1.5f))
                }

                MacroMapAgent.landmarks.forEach { lm ->
                    val cx = ox + (lm.x - lm.y) * (baseTileW / 2f)
                    val cy = oy + (lm.x + lm.y) * (baseTileH / 2f)
                    val sprite = houseSprites[lm.id]
                    if (sprite != null) {
                        val wPx = (36f * zoom).roundToInt().coerceAtLeast(26)
                        val hPx = (42f * zoom).roundToInt().coerceAtLeast(30)
                        drawImage(sprite, dstOffset = IntOffset((cx - wPx / 2f).roundToInt(), (cy - hPx + 6f).roundToInt()), dstSize = IntSize(wPx, hPx), filterQuality = FilterQuality.None)
                    }
                    if (lm.id == activeLm.id) {
                        drawCircle(Color(lm.category.accentHex), 20f, Offset(cx, cy - 14f), style = Stroke(2.5f))
                    }
                }

                carSprite?.let { car ->
                    val roadCars = listOf(
                        ((carTick % 8) + 1) to 5,
                        (8 - (carTick % 7)) to 5,
                        4 to ((carTick % 8) + 1)
                    )
                    roadCars.forEach { (rx, ry) ->
                        val cx = ox + (rx - ry) * (baseTileW / 2f)
                        val cy = oy + (rx + ry) * (baseTileH / 2f)
                        drawImage(car, dstOffset = IntOffset((cx - 12f).roundToInt(), (cy - 8f).roundToInt()), dstSize = IntSize(24, 14), filterQuality = FilterQuality.None)
                    }
                }

                val scx = ox + (animX - animY) * (baseTileW / 2f)
                val scy = oy + (animX + animY) * (baseTileH / 2f)
                val bounce = abs(sin((animX + animY) * Math.PI)).toFloat() * 5f
                simMarker?.let {
                    drawImage(it, dstOffset = IntOffset((scx - 12f).roundToInt(), (scy - 28f - bounce).roundToInt()), dstSize = IntSize(24, 26), filterQuality = FilterQuality.None)
                }
            }
        }

        // Верхний левый HUD
        Column(modifier = Modifier.align(Alignment.TopStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                actionQueue.forEach { act ->
                    Box(modifier = Modifier.size(36.dp).background(SimsBluePanel, RoundedCornerShape(8.dp)).border(1.5.dp, SimsBlueBorder, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                        Text(act.take(4), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Box(modifier = Modifier.background(SimsBluePanel, RoundedCornerShape(6.dp)).border(1.dp, SimsBlueBorder, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                val info = hoveredNeighbor?.houseTitle ?: "${activeLm.title} • ${s.statusLog}"
                Text(info, color = Color(0xFFBAE6FD), fontSize = 10.sp, maxLines = 1)
            }
            if (!inInterior) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MacroMapAgent.landmarks.forEach { lm ->
                        val selected = lm.id == activeLm.id
                        Box(
                            modifier = Modifier
                                .background(if (selected) Color(lm.category.accentHex).copy(alpha = 0.55f) else SimsBluePanel, RoundedCornerShape(6.dp))
                                .border(1.dp, if (selected) Color.White else SimsBlueBorder, RoundedCornerShape(6.dp))
                                .clickable { openLandmark(lm.id) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) { Text(lm.shortTag, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        // Верхний правый HUD
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).background(SimsBluePanel, RoundedCornerShape(10.dp)).border(1.5.dp, SimsBlueBorder, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Дн.${s.day} %02d:%02d".format(s.hour, s.minute), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("${s.simoleons} §", color = Color(0xFF4ADE80), fontWeight = FontWeight.Black, fontSize = 13.sp)
            Text("Ур.${eng.careerLevel} • ${lifetimePoints}LP", color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            SmallTagBtn(if (musicOn) "♪" else "🔇") { musicOn = !musicOn }
            SmallTagBtn("-") { zoom = (zoom - 0.15f).coerceAtLeast(0.95f) }
            SmallTagBtn("+") { zoom = (zoom + 0.15f).coerceAtMost(2.2f) }
        }

        // Всплывающее желание (как в video_2.mp4)
        if (showWishPopup && wishes.isNotEmpty()) {
            val w = wishes.first()
            Column(
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).width(190.dp).background(SimsBluePanel, RoundedCornerShape(10.dp)).border(1.5.dp, Color(0xFFFDE047), RoundedCornerShape(10.dp)).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Новое желание", color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("${w.title} (+${w.rewardSimoleons}§)", color = Color.White, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallTagBtn("ОК") { showWishPopup = false }
                    SmallTagBtn("Пропуск") { wishes = WishSystem.rollWishes(selectedTrait, jarPhrases); showWishPopup = false }
                }
            }
        }

        // Нижний левый HUD
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).background(SimsBluePanel, RoundedCornerShape(12.dp)).border(1.5.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(appearance.skinTint)).border(2.dp, SimsGreenPlumbob, CircleShape).clickable { screen = "CAS" },
                contentAlignment = Alignment.Center
            ) {
                val av = simPortrait ?: JarAssets.loadCleanPortrait(ctx)
                av?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(40.dp), contentScale = ContentScale.Crop, filterQuality = FilterQuality.None) }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.width(126.dp)) {
                Text("${appearance.name} • ${selectedQualities.take(2).joinToString()}", color = Color(0xFF93C5FD), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                SegmentedNeedBar("Еда", s.hunger)
                SegmentedNeedBar("Сон", s.energy)
                SegmentedNeedBar("Фан", s.funLevel)
                SegmentedNeedBar("Душ", s.hygiene)
            }
        }

        // Нижние кнопки
        Row(modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            J2meHudButton("CAS") { screen = "CAS" }
            J2meHudButton(if (inInterior) "Город" else "Дом") { inInterior = !inInterior }
            J2meHudButton("Каталог") { world.mode = GameMode.SHOP_CATALOG }
            J2meHudButton("Общение") { world.activeNeighborId = world.relations.firstOrNull()?.neighborId; world.mode = GameMode.SOCIAL_SCENE }
            J2meHudButton("Работа") { world.mode = GameMode.JOB_OFFER }
        }

        if (activeModal == "SHOP") {
            Box(modifier = Modifier.align(Alignment.Center).width(440.dp).background(SimsBluePanel, RoundedCornerShape(12.dp)).border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ВИТРИНА • СПРОС ${eng.shopDemand}%", color = Color(0xFFFBBF24), fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text("✕", color = Color.White, modifier = Modifier.clickable { activeModal = null })
                    }
                    eng.shopInventory.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().background(Color(0x660A192F), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${item.name} (${item.stock}шт) • ${item.sellPrice}§", color = Color.White, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SmallTagBtn("-5") { eng.changePrice(item.id, -5) }
                                SmallTagBtn("+5") { eng.changePrice(item.id, 5) }
                                SmallTagBtn("+Товар") { eng.buyStock(item.id, discount = if (selectedTrait == SimTrait.FRUGAL) 5 else 0) }
                            }
                        }
                    }
                    J2meMenuButton("Открыть кассу (продать партию)") {
                        val sold = eng.sellBatchInShop()
                        if (sold > 0) claimWishIfMatched(usedShopSale = true)
                        activeModal = null
                    }
                }
            }
        }

        if (activeModal == "CAREER" || activeModal == "CITY") {
            Box(modifier = Modifier.align(Alignment.Center).width(360.dp).background(SimsBluePanel, RoundedCornerShape(12.dp)).border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(activeLm.title.uppercase(), color = Color(0xFF93C5FD), fontWeight = FontWeight.Black)
                        Text("✕", color = Color.White, modifier = Modifier.clickable { activeModal = null })
                    }
                    Text(activeLm.actionLabel, color = Color.White, fontSize = 12.sp)
                    J2meMenuButton("Выполнить активность") {
                        eng.action(
                            officeBonus = if (selectedTrait == SimTrait.WORKAHOLIC && activeLm.category == DistrictCategory.CAREER) 25 else 0,
                            parkBonusFun = if (selectedTrait == SimTrait.PARTY && activeLm.category == DistrictCategory.PARK) 15 else 0
                        )
                        activeModal = null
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

// === J2ME_WORLD_ENGINE_HOOK ===
@Composable
fun J2meOverlayPanels(
    world: J2meWorldEngine,
    simoleons: Int,
    onSpend: (Int) -> Unit,
    onEarn: (Int) -> Unit,
    onSave: () -> Unit,
    onAcceptJob: (JobOffer) -> Unit,
    onClose: () -> Unit
) {
    world.pendingSaveLabel?.let { label ->
        AlertDialog(
            onDismissRequest = { world.cancelGuardedAction() },
            title = { Text("Сохранить игру?", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Сохранить прогресс перед действием: $label?", fontSize = 12.sp) },
            confirmButton = {
                TextButton(onClick = { world.confirmSaveAndRun(onSave) }) { Text("Да, сохранить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    val act = world.pendingSaveAction
                    world.cancelGuardedAction()
                    act?.invoke()
                }) { Text("Без сохранения") }
            }
        )
    }

    when (world.mode) {
        GameMode.SHOP_CATALOG -> {
            Column(
                modifier = Modifier.fillMaxWidth(0.92f).background(SimsBluePanel, RoundedCornerShape(12.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("КАТАЛОГ МЕБЕЛИ И ПРОДУКТОВ • $simoleons §", color = Color(0xFFFDE047), fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text("✕", color = Color.White, modifier = Modifier.clickable { onClose() })
                }
                J2meCatalog.furniture.take(4).forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${item.name} • ${item.buyPrice}§", color = Color.White, fontSize = 11.sp)
                        SmallTagBtn("Купить и поставить") { world.buyFurniture(item, simoleons, onSpend) }
                    }
                }
                HorizontalDivider(color = SimsBlueBorder.copy(alpha = 0.4f))
                J2meCatalog.groceries.forEach { item ->
                    val have = world.inventoryCounts[item.id] ?: 0
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${item.name} (в сумке: $have) • ${item.buyPrice}/${item.sellPrice}§", color = Color.White, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            SmallTagBtn("+1") { world.buyGrocery(item, 1, simoleons, onSpend) }
                            SmallTagBtn("Продать") { world.sellGrocery(item, 1, onEarn) }
                        }
                    }
                }
            }
        }
        GameMode.SOCIAL_SCENE -> {
            val neighbor = world.relations.firstOrNull { it.neighborId == world.activeNeighborId } ?: world.relations.first()
            world.activeNeighborId = neighbor.neighborId
            Column(
                modifier = Modifier.fillMaxWidth(0.9f).background(SimsBluePanel, RoundedCornerShape(12.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${neighbor.name} • ${neighbor.label} (Дружба ${neighbor.friendship}, Романтика ${neighbor.romance})", color = Color(0xFFF9A8D4), fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Text("✕", color = Color.White, modifier = Modifier.clickable { onClose() })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    SocialCategory.entries.forEach { cat ->
                        SmallTagBtn(if (world.activeSocialCategory == cat) "★ ${cat.title}" else cat.title) {
                            world.activeSocialCategory = cat
                        }
                    }
                }
                val actions = when (world.activeSocialCategory) {
                    SocialCategory.ROMANTIC -> listOf("Flirt", "Hold Hands", "Hot Smooch", "WooHoo")
                    SocialCategory.FUNNY -> listOf("Tell Joke", "Tickle")
                    SocialCategory.RUDE -> listOf("Insult", "Argue")
                    SocialCategory.BYE -> listOf("Say Goodbye")
                    else -> listOf("Greet Warmly", "Chat About Day", "Compliment")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    actions.forEach { act ->
                        SmallTagBtn(act) { world.performSocial(world.activeSocialCategory, act) }
                    }
                }
                Text(world.socialLog, color = Color(0xFFBAE6FD), fontSize = 11.sp)
            }
        }
        GameMode.JOB_OFFER -> {
            Column(
                modifier = Modifier.fillMaxWidth(0.9f).background(SimsBluePanel, RoundedCornerShape(12.dp))
                    .border(2.dp, SimsBlueBorder, RoundedCornerShape(12.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ВАКАНСИИ ГОРОДА", color = Color(0xFF4ADE80), fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text("✕", color = Color.White, modifier = Modifier.clickable { onClose() })
                }
                J2meCatalog.jobs.forEach { job ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${job.role} (${job.venue}) • ${job.pay}§ • Босс: ${job.boss}", color = Color.White, fontSize = 11.sp)
                        SmallTagBtn("Устроиться") { onAcceptJob(job); onClose() }
                    }
                }
            }
        }
        else -> Unit
    }
}
