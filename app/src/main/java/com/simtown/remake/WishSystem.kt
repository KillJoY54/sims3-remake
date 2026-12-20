package com.simtown.remake

import kotlin.random.Random

data class SimWish(
    val id: String,
    val title: String,
    val rewardSimoleons: Int,
    val rewardLp: Int,
    val targetTile: TileType? = null,
    val requiresEat: Boolean = false,
    val requiresShopSale: Boolean = false
)

object WishSystem {
    fun rollWishes(trait: SimTrait, jarPhrases: List<String>): List<SimWish> {
        val pool = mutableListOf(
            SimWish("office", "Смена в офисе", 60, 15, targetTile = TileType.OFFICE),
            SimWish("eat", "Перекусить дома", 35, 10, targetTile = TileType.HOME, requiresEat = true),
            SimWish("shop", "Продажа в лавке", 75, 20, targetTile = TileType.SHOP, requiresShopSale = true),
            SimWish("park", "Отдых в парке", 40, 12, targetTile = TileType.PARK)
        )
        when (trait) {
            SimTrait.WORKAHOLIC -> pool.add(SimWish("ot", "Сверхурочные", 85, 25, targetTile = TileType.OFFICE))
            SimTrait.COOK -> pool.add(SimWish("feast", "Домашний обед", 50, 15, targetTile = TileType.HOME, requiresEat = true))
            SimTrait.PARTY -> pool.add(SimWish("walk", "Променад", 55, 18, targetTile = TileType.PARK))
            SimTrait.FRUGAL -> pool.add(SimWish("deal", "Выгодная касса", 80, 20, targetTile = TileType.SHOP, requiresShopSale = true))
        }
        val picked = pool.shuffled(Random(System.nanoTime())).take(2).toMutableList()
        val hint = jarPhrases.firstOrNull { it.length in 8..28 }
        if (hint != null && picked.isNotEmpty()) {
            picked[0] = picked[0].copy(title = "${picked[0].title} • $hint")
        }
        return picked
    }
}
