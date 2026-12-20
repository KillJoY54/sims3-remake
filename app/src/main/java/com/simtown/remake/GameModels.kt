package com.simtown.remake

enum class TileType(
    val title: String,
    val shortTag: String,
    val baseColor: Long,
    val roofColor: Long
) {
    GRASS("Газон", "", 0xFF3F7D3B, 0xFF3F7D3B),
    ROAD("Дорога", "", 0xFF353B46, 0xFF353B46),
    SIDEWALK("Тротуар", "", 0xFF7B8494, 0xFF7B8494),
    HOME("Дом сима", "ДОМ", 0xFF8C583A, 0xFFD96B43),
    SHOP("Лавка", "SHOP", 0xFF7A5C1E, 0xFFF2B705),
    OFFICE("Офис", "РАБ", 0xFF2B4C7E, 0xFF5DA9E9),
    PARK("Парк", "ПАРК", 0xFF2E6F40, 0xFF52B788)
}

data class MapTile(val x: Int, val y: Int, val type: TileType)

data class ShopItem(
    val id: String,
    val name: String,
    val buyCost: Int,
    var sellPrice: Int,
    var stock: Int
)

data class SimProfile(
    val name: String = "Алекс",
    val mood: String = "Бодрый",
    var simoleons: Int = 850,
    var hunger: Int = 80,
    var energy: Int = 85,
    var funLevel: Int = 75,
    var hygiene: Int = 90,
    var gridX: Int = 1,
    var gridY: Int = 1,
    var day: Int = 1,
    var hour: Int = 8,
    var minute: Int = 0,
    var statusLog: String = "Нажми на участок на карте или вкладку внизу"
)
