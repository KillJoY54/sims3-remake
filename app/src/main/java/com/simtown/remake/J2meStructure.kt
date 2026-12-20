package com.simtown.remake

enum class GameMode {
    INTERIOR,
    MAP_VIEW,
    SOCIAL_SCENE,
    SHOP_CATALOG,
    JOB_OFFER
}

enum class SocialCategory(val title: String) {
    GREET("Приветствовать"),
    TALK("Обсудить..."),
    FUNNY("Пошутить..."),
    ROMANTIC("Романтика..."),
    NICE("Быть милым..."),
    RUDE("Нагрубить..."),
    BYE("Прощаться")
}

data class CatalogItem(
    val id: String,
    val name: String,
    val buyPrice: Int,
    val sellPrice: Int,
    val maxStack: Int,
    val stock: Int = 0
)

data class JobOffer(
    val career: String,
    val role: String,
    val pay: Int,
    val venue: String,
    val boss: String,
    val schedule: String
)

data class SimAction(
    val id: String,
    val label: String,
    val hungerDelta: Int = 0,
    val energyDelta: Int = 0,
    val hygieneDelta: Int = 0,
    val funDelta: Int = 0,
    val minutes: Int = 15,
    val triggersSavePrompt: Boolean = false
)

object J2meCatalog {
    val furniture: List<CatalogItem> = listOf(
        CatalogItem("bed_cheap", "Дешёвая кровать", 450, 225, 1, 1),
        CatalogItem("bed_modern", "Современная кровать", 1400, 700, 1, 0),
        CatalogItem("fridge_cheap", "Холодильник", 500, 250, 1, 1),
        CatalogItem("shower_cheap", "Душевая", 550, 275, 1, 1),
        CatalogItem("tv_retro", "Ретро-ТВ", 350, 175, 1, 1),
        CatalogItem("tv_flat", "Плазма", 1600, 800, 1, 0)
    )

    val groceries: List<CatalogItem> = listOf(
        CatalogItem("beans", "Бобы", 30, 65, 10, 0),
        CatalogItem("spinach", "Шпинат", 35, 70, 10, 0),
        CatalogItem("trout", "Форель", 300, 650, 5, 0),
        CatalogItem("tuna", "Тунец", 160, 320, 5, 0)
    )

    val jobs: List<JobOffer> = listOf(
        JobOffer("Бизнес", "Делопроизводитель", 80, "Quickmart", "Берни", "Пн–Пт • 08:30–16:30"),
        JobOffer("Медицина", "Санитар", 95, "Больница", "Доктор Кей", "Вт–Сб • 09:00–17:00")
    )

    val loadingStages = listOf(
        "Building houses...",
        "Planting trees...",
        "Paving roads..."
    )
}
