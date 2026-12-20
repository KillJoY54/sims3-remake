package com.simtown.remake

enum class DistrictCategory(val label: String, val accentHex: Long) {
    HOME("Жильё", 0xFFF97316),
    SHOP("Магазины", 0xFFEAB308),
    CAREER("Карьера", 0xFF38BDF8),
    VENUE("Город", 0xFFA855F7),
    PARK("Отдых", 0xFF22C55E)
}

data class TownLandmark(
    val id: String,
    val title: String,
    val shortTag: String,
    val x: Int,
    val y: Int,
    val category: DistrictCategory,
    val atlasCol: Int,
    val atlasRow: Int,
    val actionLabel: String,
    val payDelta: Int = 0,
    val hungerDelta: Int = 0,
    val energyDelta: Int = 0,
    val funDelta: Int = 0,
    val hygieneDelta: Int = 0
)

object MacroMapAgent {
    val landmarks: List<TownLandmark> = listOf(
        TownLandmark("home", "Дом сима", "ДОМ", 1, 1, DistrictCategory.HOME, 0, 0, "Отдохнуть дома", energyDelta = 35, hungerDelta = 25, hygieneDelta = 25),
        TownLandmark("neighbor", "Дом соседей", "СОС", 3, 1, DistrictCategory.HOME, 1, 0, "Пообщаться", funDelta = 25, energyDelta = -10),
        TownLandmark("park", "Центральный парк", "ПАРК", 6, 1, DistrictCategory.PARK, 0, 1, "Прогулка у фонтана", funDelta = 30, energyDelta = -5),
        TownLandmark("beach", "Пляж", "ПЛЯЖ", 8, 2, DistrictCategory.PARK, 1, 1, "Загар и купание", funDelta = 35, hygieneDelta = 15, energyDelta = -10),

        TownLandmark("shop", "Продуктовая лавка", "ЛАВ", 1, 4, DistrictCategory.SHOP, 0, 0, "Открыть витрину"),
        TownLandmark("boutique", "Бутик одежды", "БУТ", 3, 4, DistrictCategory.SHOP, 1, 0, "Обновить стиль", funDelta = 20, payDelta = -45),
        TownLandmark("bookstore", "Книжный и хобби", "КНИГ", 1, 7, DistrictCategory.SHOP, 0, 1, "Купить гид", funDelta = 25, payDelta = -30),

        TownLandmark("office", "Бизнес-центр", "РАБ", 6, 4, DistrictCategory.CAREER, 1, 0, "Закрыть смену", payDelta = 160, energyDelta = -25, funDelta = -10),
        TownLandmark("hospital", "Больница", "МЕД", 8, 5, DistrictCategory.CAREER, 0, 1, "Дежурство", payDelta = 185, energyDelta = -30, hygieneDelta = 10),
        TownLandmark("cityhall", "Ратуша", "МЭР", 6, 7, DistrictCategory.VENUE, 1, 1, "Приём граждан", payDelta = 140, funDelta = 10, energyDelta = -15),
        TownLandmark("theater", "Кино и клуб", "КЛУБ", 8, 8, DistrictCategory.VENUE, 0, 0, "Вечеринка", funDelta = 40, energyDelta = -20, payDelta = -25)
    )

    fun landmarkAt(x: Int, y: Int): TownLandmark? = landmarks.firstOrNull { it.x == x && it.y == y }
}
