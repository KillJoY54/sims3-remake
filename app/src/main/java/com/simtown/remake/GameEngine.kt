package com.simtown.remake
import androidx.compose.runtime.*
import kotlin.random.Random

class GameEngine {
    val gridSize = 6
    val mapTiles = mutableStateListOf<MapTile>()
    var sim by mutableStateOf(SimProfile()); private set
    val shopInventory = mutableStateListOf(
        ShopItem("pie", "Пирог", 15, 30, 3),
        ShopItem("lamp", "Лампа", 40, 75, 2),
        ShopItem("toy", "Лама", 25, 50, 4)
    )
    init {
        for (y in 0 until gridSize) for (x in 0 until gridSize) {
            val t = when {
                x == 1 && y == 1 -> TileType.HOME; x == 4 && y == 1 -> TileType.SHOP
                x == 4 && y == 4 -> TileType.OFFICE; x == 1 && y == 4 -> TileType.PARK
                x == 2 || y == 2 -> TileType.ROAD; else -> TileType.GRASS
            }
            mapTiles.add(MapTile(x, y, t))
        }
    }
    fun moveTo(t: MapTile) { sim = sim.copy(gridX = t.x, gridY = t.y, statusLog = "Локация: ${t.type.title}"); tick(15) }
    fun currentTile() = mapTiles.first { it.x == sim.gridX && it.y == sim.gridY }
    fun action() {
        when (currentTile().type) {
            TileType.HOME -> { sim = sim.copy(energy = (sim.energy+35).coerceIn(0,100), hunger = (sim.hunger+20).coerceIn(0,100), hygiene = (sim.hygiene+25).coerceIn(0,100), statusLog = "Отдохнул дома"); tick(60) }
            TileType.OFFICE -> { sim = sim.copy(simoleons = sim.simoleons+140, energy = (sim.energy-25).coerceIn(0,100), statusLog = "+140 § за смену"); tick(120) }
            TileType.PARK -> { sim = sim.copy(funLevel = (sim.funLevel+30).coerceIn(0,100), statusLog = "Погулял в парке"); tick(45) }
            TileType.SHOP -> {
                val avail = shopInventory.filter { it.stock > 0 }
                if (avail.isEmpty()) { sim = sim.copy(statusLog = "Витрина пуста!"); return }
                val item = avail.random(); val i = shopInventory.indexOfFirst { it.id == item.id }
                if (Random.nextFloat() < 0.75f) {
                    shopInventory[i] = item.copy(stock = item.stock - 1)
                    sim = sim.copy(simoleons = sim.simoleons + item.sellPrice, statusLog = "Продано: ${item.name} (+${item.sellPrice} §)")
                } else sim = sim.copy(statusLog = "Клиенты ушли без покупки")
                tick(45)
            }
            else -> sim = sim.copy(statusLog = "Выбери здание")
        }
    }
    fun buyStock(id: String) {
        val i = shopInventory.indexOfFirst { it.id == id }; if (i == -1) return
        val item = shopInventory[i]; if (sim.simoleons < item.buyCost) return
        sim = sim.copy(simoleons = sim.simoleons - item.buyCost, statusLog = "Закуплено: ${item.name}")
        shopInventory[i] = item.copy(stock = item.stock + 1)
    }
    private fun tick(m: Int) {
        var tot = sim.hour * 60 + sim.minute + m; var d = sim.day
        while (tot >= 1440) { tot -= 1440; d++ }
        sim = sim.copy(day = d, hour = tot / 60, minute = tot % 60,
            hunger = (sim.hunger - 3).coerceIn(0,100), energy = (sim.energy - 3).coerceIn(0,100),
            funLevel = (sim.funLevel - 2).coerceIn(0,100), hygiene = (sim.hygiene - 2).coerceIn(0,100))
    }
}
