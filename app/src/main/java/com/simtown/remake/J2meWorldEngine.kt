package com.simtown.remake

data class NeighborRelation(
    val neighborId: String,
    val name: String,
    val houseTitle: String,
    val friendship: Int = 10,
    val romance: Int = 0
) {
    val label: String
        get() = when {
            romance >= 70 -> "Страстный роман"
            romance >= 30 -> "Зарождающийся роман"
            friendship >= 60 -> "Лучший друг"
            friendship >= 25 -> "Знакомый"
            else -> "Незнакомец"
        }
}

data class PlacedFurniture(
    val uid: String,
    val itemId: String,
    val name: String,
    val xFrac: Float,
    val yFrac: Float,
    val actions: List<String>
)

class J2meWorldEngine {
    var mode: GameMode = GameMode.INTERIOR
    var pendingSaveAction: (() -> Unit)? = null
    var pendingSaveLabel: String? = null

    var placementItem: CatalogItem? = null
    var activeNeighborId: String? = null
    var activeSocialCategory: SocialCategory = SocialCategory.GREET
    var socialLog: String = "Выберите категорию общения"
    var acceptedJob: JobOffer? = null

    val inventoryCounts = mutableMapOf(
        "beans" to 2,
        "spinach" to 1,
        "trout" to 0,
        "tuna" to 0
    )

    val placedFurniture = mutableListOf(
        PlacedFurniture("f1", "bed_cheap", "Кровать", 0.78f, 0.36f, listOf("Спать", "Вздремнуть", "Расслабиться")),
        PlacedFurniture("f2", "fridge_cheap", "Холодильник", 0.22f, 0.25f, listOf("Перекусить", "Готовить")),
        PlacedFurniture("f3", "shower_cheap", "Душевая", 0.54f, 0.22f, listOf("Принять душ")),
        PlacedFurniture("f4", "tv_retro", "ТВ", 0.50f, 0.62f, listOf("Смотреть ТВ", "Играть"))
    )

    val relations = mutableStateListOfNeighbors()

    fun requestGuardedAction(label: String, action: () -> Unit) {
        pendingSaveLabel = label
        pendingSaveAction = action
    }

    fun confirmSaveAndRun(onSave: () -> Unit) {
        onSave()
        val act = pendingSaveAction
        pendingSaveLabel = null
        pendingSaveAction = null
        act?.invoke()
    }

    fun cancelGuardedAction() {
        pendingSaveLabel = null
        pendingSaveAction = null
    }

    fun buyFurniture(item: CatalogItem, currentSimoleons: Int, onSpend: (Int) -> Unit): Boolean {
        if (currentSimoleons < item.buyPrice) return false
        onSpend(item.buyPrice)
        placementItem = item
        mode = GameMode.INTERIOR
        return true
    }

    fun placePendingFurniture(xFrac: Float, yFrac: Float): Boolean {
        val item = placementItem ?: return false
        val actions = when {
            item.id.startsWith("bed") -> listOf("Спать", "Вздремнуть", "Расслабиться")
            item.id.startsWith("fridge") -> listOf("Перекусить", "Готовить")
            item.id.startsWith("shower") -> listOf("Принять душ")
            else -> listOf("Смотреть ТВ", "Играть")
        }
        placedFurniture.add(
            PlacedFurniture(
                uid = "f_${System.currentTimeMillis()}",
                itemId = item.id,
                name = item.name,
                xFrac = xFrac.coerceIn(0.15f, 0.85f),
                yFrac = yFrac.coerceIn(0.20f, 0.80f),
                actions = actions
            )
        )
        placementItem = null
        return true
    }

    fun buyGrocery(item: CatalogItem, qty: Int, currentSimoleons: Int, onSpend: (Int) -> Unit): Boolean {
        val total = item.buyPrice * qty
        if (qty <= 0 || currentSimoleons < total) return false
        onSpend(total)
        inventoryCounts[item.id] = (inventoryCounts[item.id] ?: 0) + qty
        return true
    }

    fun sellGrocery(item: CatalogItem, qty: Int, onEarn: (Int) -> Unit): Boolean {
        val have = inventoryCounts[item.id] ?: 0
        if (qty <= 0 || have < qty) return false
        inventoryCounts[item.id] = have - qty
        onEarn(item.sellPrice * qty)
        return true
    }

    fun performSocial(category: SocialCategory, interaction: String): String {
        val id = activeNeighborId ?: return "Сосед не выбран"
        val idx = relations.indexOfFirst { it.neighborId == id }
        if (idx < 0) return "Контакт не найден"
        val cur = relations[idx]

        val updated = when (category) {
            SocialCategory.GREET -> cur.copy(friendship = (cur.friendship + 8).coerceAtMost(100))
            SocialCategory.TALK -> cur.copy(friendship = (cur.friendship + 10).coerceAtMost(100))
            SocialCategory.FUNNY -> cur.copy(friendship = (cur.friendship + 12).coerceAtMost(100), romance = (cur.romance + 4).coerceAtMost(100))
            SocialCategory.NICE -> cur.copy(friendship = (cur.friendship + 14).coerceAtMost(100), romance = (cur.romance + 6).coerceAtMost(100))
            SocialCategory.ROMANTIC -> {
                if (interaction == "WooHoo" && cur.romance < 65) {
                    socialLog = "Нужен романтический уровень 65+ для WooHoo (сейчас ${cur.romance})"
                    return socialLog
                }
                val gain = if (interaction == "Hot Smooch" || interaction == "WooHoo") 18 else 14
                cur.copy(romance = (cur.romance + gain).coerceAtMost(100), friendship = (cur.friendship + 5).coerceAtMost(100))
            }
            SocialCategory.RUDE -> cur.copy(friendship = (cur.friendship - 18).coerceAtLeast(-100), romance = (cur.romance - 15).coerceAtLeast(0))
            SocialCategory.BYE -> cur
        }
        relations[idx] = updated
        socialLog = "${cur.name}: $interaction (${updated.label})"
        return socialLog
    }
}

private fun mutableStateListOfNeighbors(): MutableList<NeighborRelation> = mutableListOf(
    NeighborRelation("n1", "Марсель и Тереза", "Дом: Марсель и Тереза", 25, 10),
    NeighborRelation("n2", "Мэгги и Аяши", "Дом: Мэгги и Аяши", 15, 20),
    NeighborRelation("n3", "Рут", "Дом: Рут", 40, 55),
    NeighborRelation("n4", "Дерри", "Дом: Дерри", 30, 35)
)
