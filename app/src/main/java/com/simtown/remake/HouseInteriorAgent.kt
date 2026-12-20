package com.simtown.remake

data class RoomObject(
    val id: String,
    val title: String,
    val room: String,
    val x: Float,
    val y: Float,
    val actions: List<String>
)

data class NeighborHouse(
    val id: String,
    val owner: String,
    val houseTitle: String,
    val x: Int,
    val y: Int,
    val relation: Int = 15
)

object HouseInteriorAgent {
    val objects: List<RoomObject> = listOf(
        RoomObject("bed", "Хорошая кровать", "Спальня", 0.80f, 0.42f, listOf("Спать", "Вздремнуть")),
        RoomObject("fridge", "Холодильник", "Кухня", 0.25f, 0.28f, listOf("Перекусить", "Приготовить отбивную")),
        RoomObject("stove", "Плита", "Кухня", 0.16f, 0.36f, listOf("Готовить ужин")),
        RoomObject("tv", "Телевизор", "Гостиная", 0.52f, 0.58f, listOf("Смотреть ТВ", "Играть")),
        RoomObject("shower", "Душевая", "Санузел", 0.58f, 0.24f, listOf("Принять душ")),
        RoomObject("toilet", "Унитаз", "Санузел", 0.44f, 0.22f, listOf("Использовать")),
        RoomObject("door", "Входная дверь", "Прихожая", 0.68f, 0.74f, listOf("Выйти в город", "Карта города"))
    )

    val neighbors: List<NeighborHouse> = listOf(
        NeighborHouse("n1", "Марсель и Тереза", "Дом: Марсель и Тереза", 2, 2, 25),
        NeighborHouse("n2", "Мэгги и Аяши", "Дом: Мэгги и Аяши", 6, 2, 10),
        NeighborHouse("n3", "Ажек и Ахилл", "Дом: Ажек и Ахилл", 7, 6, 5),
        NeighborHouse("n4", "Золтер", "Дом: Золтер", 2, 7, 20)
    )
}
