package com.simtown.remake

import androidx.compose.runtime.*
import kotlin.random.Random

class GameEngine {
    val gridSize = 10
    val mapTiles = mutableStateListOf<MapTile>()
    var sim by mutableStateOf(SimProfile(gridX = 1, gridY = 1))
    var activeLandmark by mutableStateOf(MacroMapAgent.landmarks.first())
        private set

    var careerLevel by mutableStateOf(1)
        private set
    var shiftsCompleted by mutableStateOf(0)
        private set
    var shopDemand by mutableStateOf(72)
        private set

    val shopInventory = mutableStateListOf(
        ShopItem("pie", "Пирог", 15, 32, 3),
        ShopItem("lamp", "Лампа", 40, 78, 2),
        ShopItem("toy", "Фигурка ламы", 25, 54, 4),
        ShopItem("coffee", "Кофе-сет", 18, 38, 2),
        ShopItem("outfit", "Куртка", 35, 72, 2)
    )

    init {
        val landmarkCoords = MacroMapAgent.landmarks.associate { (it.x to it.y) to it }
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val lm = landmarkCoords[x to y]
                val type = when {
                    lm?.id == "home" || lm?.id == "neighbor" -> TileType.HOME
                    lm?.id == "shop" || lm?.id == "boutique" || lm?.id == "bookstore" -> TileType.SHOP
                    lm?.id == "office" || lm?.id == "hospital" -> TileType.OFFICE
                    lm?.id == "park" || lm?.id == "beach" -> TileType.PARK
                    x == 4 || y == 5 -> TileType.ROAD
                    x == 5 || y == 6 -> TileType.SIDEWALK
                    else -> TileType.GRASS
                }
                mapTiles.add(MapTile(x, y, type))
            }
        }
    }

    fun moveToLandmark(id: String) {
        val lm = MacroMapAgent.landmarks.firstOrNull { it.id == id } ?: return
        activeLandmark = lm
        sim = sim.copy(gridX = lm.x, gridY = lm.y, statusLog = "Прибытие: ${lm.title}")
        tick(15)
    }

    fun moveTo(x: Int, y: Int) {
        val t = mapTiles.firstOrNull { it.x == x && it.y == y } ?: return
        val lm = MacroMapAgent.landmarkAt(x, y)
        if (lm != null) activeLandmark = lm
        val label = lm?.title ?: t.type.title
        sim = sim.copy(gridX = x, gridY = y, statusLog = "Переход: $label")
        tick(15)
    }

    fun currentTile(): MapTile = mapTiles.firstOrNull { it.x == sim.gridX && it.y == sim.gridY }
        ?: mapTiles.first()

    fun changePrice(id: String, delta: Int) {
        val i = shopInventory.indexOfFirst { it.id == id }; if (i == -1) return
        val item = shopInventory[i]
        shopInventory[i] = item.copy(sellPrice = (item.sellPrice + delta).coerceAtLeast(item.buyCost + 5))
        shopDemand = (shopDemand - delta / 2).coerceIn(25, 95)
    }

    fun buyStock(id: String, discount: Int = 0) {
        val i = shopInventory.indexOfFirst { it.id == id }; if (i == -1) return
        val item = shopInventory[i]
        val cost = (item.buyCost - discount).coerceAtLeast(1)
        if (sim.simoleons < cost) {
            sim = sim.copy(statusLog = "Не хватает § на закупку")
            return
        }
        sim = sim.copy(simoleons = sim.simoleons - cost, statusLog = "Закуплено: ${item.name}")
        shopInventory[i] = item.copy(stock = item.stock + 1)
    }

    fun sellBatchInShop(): Int {
        val avail = shopInventory.filter { it.stock > 0 }
        if (avail.isEmpty()) {
            sim = sim.copy(statusLog = "Полки пусты — закупи товар")
            return 0
        }
        var sold = 0
        var earned = 0
        for (item in avail.take(2)) {
            val idx = shopInventory.indexOfFirst { it.id == item.id }
            val ratio = item.sellPrice.toFloat() / item.buyCost.coerceAtLeast(1)
            val chance = ((shopDemand / 100f) * if (ratio <= 2.1f) 1.0f else 0.55f).coerceIn(0.15f, 0.92f)
            if (Random.nextFloat() < chance) {
                shopInventory[idx] = item.copy(stock = item.stock - 1)
                earned += item.sellPrice
                sold++
            }
        }
        if (sold == 0) {
            sim = sim.copy(statusLog = "Покупатели ждут снижения цен")
        } else {
            sim = sim.copy(
                simoleons = sim.simoleons + earned,
                funLevel = (sim.funLevel + 6 * sold).coerceIn(0, 100),
                statusLog = "Продано шт.: $sold (+$earned §)"
            )
        }
        tick(45)
        return sold
    }

    fun eat(bonusHunger: Int = 0) {
        sim = sim.copy(
            hunger = (sim.hunger + 38 + bonusHunger).coerceIn(0, 100),
            funLevel = (sim.funLevel + 8).coerceIn(0, 100),
            statusLog = "Плотный обед дома"
        )
        tick(30)
    }

    fun sleepUntilMorning() {
        val nextDay = if (sim.hour >= 6) sim.day + 1 else sim.day
        sim = sim.copy(
            day = nextDay,
            hour = 7,
            minute = 0,
            energy = 100,
            hygiene = (sim.hygiene + 35).coerceIn(0, 100),
            statusLog = "Выспался до утра (День $nextDay)"
        )
    }

    fun action(officeBonus: Int = 0, parkBonusFun: Int = 0) {
        val lm = MacroMapAgent.landmarkAt(sim.gridX, sim.gridY) ?: activeLandmark
        activeLandmark = lm

        if (lm.id == "shop") {
            sellBatchInShop()
            return
        }

        val isCareer = lm.category == DistrictCategory.CAREER
        val fatiguePenalty = if (isCareer && sim.energy < 25) -35 else 0
        val levelBonus = if (isCareer) (careerLevel - 1) * 30 else 0
        val extraPay = if (isCareer) officeBonus + levelBonus + fatiguePenalty else 0
        val extraFun = if (lm.category == DistrictCategory.PARK) parkBonusFun else 0
        val nextMoney = (sim.simoleons + lm.payDelta + extraPay).coerceAtLeast(0)

        if (isCareer) {
            shiftsCompleted++
            if (shiftsCompleted % 3 == 0) careerLevel++
        }

        sim = sim.copy(
            simoleons = nextMoney,
            hunger = (sim.hunger + lm.hungerDelta).coerceIn(0, 100),
            energy = (sim.energy + lm.energyDelta).coerceIn(0, 100),
            funLevel = (sim.funLevel + lm.funDelta + extraFun).coerceIn(0, 100),
            hygiene = (sim.hygiene + lm.hygieneDelta).coerceIn(0, 100),
            statusLog = if (isCareer) "${lm.title}: смена (ур.$careerLevel)" else "${lm.title}: ${lm.actionLabel}"
        )
        tick(if (isCareer) 120 else 45)
    }

    private fun tick(m: Int) {
        var tot = sim.hour * 60 + sim.minute + m
        var d = sim.day
        while (tot >= 1440) { tot -= 1440; d++ }
        val h = (sim.hunger - 2).coerceIn(0, 100)
        val e = (sim.energy - 2).coerceIn(0, 100)
        val f = (sim.funLevel - 2).coerceIn(0, 100)
        val y = (sim.hygiene - 1).coerceIn(0, 100)
        val avg = (h + e + f + y) / 4
        val mood = when {
            avg >= 75 -> "В ударе"
            avg >= 45 -> "Норм"
            else -> "На грани"
        }
        sim = sim.copy(day = d, hour = tot / 60, minute = tot % 60, hunger = h, energy = e, funLevel = f, hygiene = y, mood = mood)
    }
}
