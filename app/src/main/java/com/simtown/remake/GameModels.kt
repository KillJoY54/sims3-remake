package com.simtown.remake
enum class TileType(val title: String, val colorHex: Long) {
    GRASS("Газон", 0xFF6BBF59), ROAD("Дорога", 0xFF5A5E6B), HOME("Мой дом", 0xFFE88D67),
    SHOP("Магазинчик", 0xFFF3B700), OFFICE("Работа", 0xFF4A90E2), PARK("Парк", 0xFF3E8E41)
}
data class MapTile(val x: Int, val y: Int, val type: TileType)
data class ShopItem(val id: String, val name: String, val buyCost: Int, var sellPrice: Int, var stock: Int)
data class SimProfile(
    val name: String = "Алекс", var simoleons: Int = 650, var hunger: Int = 80,
    var energy: Int = 85, var funLevel: Int = 75, var hygiene: Int = 90,
    var gridX: Int = 1, var gridY: Int = 1, var day: Int = 1, var hour: Int = 9,
    var minute: Int = 0, var statusLog: String = "Добро пожаловать!"
)
