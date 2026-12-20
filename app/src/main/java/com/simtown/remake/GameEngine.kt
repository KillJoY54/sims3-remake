package com.simtown.remake

import androidx.compose.runtime.*
import kotlin.random.Random

class GameEngine {
    val gridSize = 8
    val mapTiles = mutableStateListOf<MapTile>()
    var sim by mutableStateOf(SimProfile(gridX = 1, gridY = 1))

    val shopInventory = mutableStateListOf(
        ShopItem("pie", "Пирог", 15, 32, 3),
        ShopItem("lamp", "Лампа", 40, 78, 2),
        ShopItem("toy", "Фигурка ламы", 25, 54, 4),
        ShopItem("coffee", "Кофе-сет", 18, 38, 2)
    )

    init {
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val t = when {
                    x == 1 && y == 1 -> TileType.HOME
                    x == 5 && y == 1 -> TileType.SHOP
                    x == 5 && y == 5 -> TileType.OFFICE
                    (x == 1 && y == 5) || (x == 2 && y == 5) -> TileType.PARK
                    x == 3 || y == 3 -> TileType.ROAD
                    (x == 1 && y == 2) || (x == 2 && y == 2) || (x == 4 && y == 2) || (x == 5 && y == 2) -> TileType.SIDEWALK
                    (x == 1 && y == 4) || (x == 4 && y == 4) || (x == 5 && y == 4) -> TileType.SIDEWALK
                    else -> TileType.GRASS
                }
                mapTiles.add(MapTile(x, y, t))
            }
        }
    }

    fun moveTo(x: Int, y: Int) {
        val t = mapTiles.firstOrNull { it.x == x && it.y == y } ?: return
        sim = sim.copy(gridX = x, gridY = y, statusLog = "Переход: ${t.type.title}")
        tick(15)
    }

    fun currentTile(): MapTile = mapTiles.firstOrNull { it.x == sim.gridX && it.y == sim.gridY }
        ?: mapTiles.first()

    fun changePrice(id: String, delta: Int) {
        val i = shopInventory.indexOfFirst { it.id == id }; if (i == -1) return
        val item = shopInventory[i]
        shopInventory[i] = item.copy(sellPrice = (item.sellPrice + delta).coerceAtLeast(item.buyCost + 5))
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

    fun eat(bonusHunger: Int = 0) {
        sim = sim.copy(
            hunger = (sim.hunger + 35 + bonusHunger).coerceIn(0, 100),
            funLevel = (sim.funLevel + 5).coerceIn(0, 100),
            statusLog = "Дом: перекус на кухне"
        )
        tick(25)
    }

    fun action(officeBonus: Int = 0, parkBonusFun: Int = 0) {
        when (currentTile().type) {
            TileType.HOME -> {
                sim = sim.copy(
                    energy = (sim.energy + 35).coerceIn(0, 100),
                    hunger = (sim.hunger + 25).coerceIn(0, 100),
                    hygiene = (sim.hygiene + 25).coerceIn(0, 100),
                    statusLog = "Дом: душ, еда и сон восстановлены"
                )
                tick(60)
            }
            TileType.OFFICE -> {
                val pay = 160 + officeBonus
                sim = sim.copy(
                    simoleons = sim.simoleons + pay,
                    energy = (sim.energy - 25).coerceIn(0, 100),
                    funLevel = (sim.funLevel - 10).coerceIn(0, 100),
                    statusLog = "Смена закрыта: +$pay §"
                )
                tick(120)
            }
            TileType.PARK -> {
                sim = sim.copy(
                    funLevel = (sim.funLevel + 30 + parkBonusFun).coerceIn(0, 100),
                    energy = (sim.energy - 5).coerceIn(0, 100),
                    statusLog = "Прогулка у фонтана в парке"
                )
                tick(45)
            }
            TileType.SHOP -> {
                val avail = shopInventory.filter { it.stock > 0 }
                if (avail.isEmpty()) {
                    sim = sim.copy(statusLog = "Полки пусты — закупи товар")
                    return
                }
                val item = avail.random()
                val i = shopInventory.indexOfFirst { it.id == item.id }
                val ratio = item.sellPrice.toFloat() / item.buyCost.coerceAtLeast(1)
                val chance = if (ratio <= 2.1f) 0.8f else 0.35f
                if (Random.nextFloat() < chance) {
                    shopInventory[i] = item.copy(stock = item.stock - 1)
                    sim = sim.copy(
                        simoleons = sim.simoleons + item.sellPrice,
                        funLevel = (sim.funLevel + 8).coerceIn(0, 100),
                        statusLog = "Касса: продан ${item.name} (+${item.sellPrice} §)"
                    )
                } else {
                    sim = sim.copy(statusLog = "Цена высоковата — покупатели ушли")
                }
                tick(45)
            }
            else -> sim = sim.copy(statusLog = "Выбери Дом, Лавку, Офис или Парк")
        }
    }

    private fun tick(m: Int) {
        var tot = sim.hour * 60 + sim.minute + m
        var d = sim.day
        while (tot >= 1440) { tot -= 1440; d++ }
        val h = (sim.hunger - 1).coerceIn(0, 100)
        val e = (sim.energy - 1).coerceIn(0, 100)
        val f = (sim.funLevel - 1).coerceIn(0, 100)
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
