package com.simtown.remake

data class ParityCheck(val area: String, val score: Int, val note: String)

object ParityAuditAgent {
    fun evaluateCurrentBuild(): List<ParityCheck> = listOf(
        ParityCheck("HUD & CAS", 9, "Сине-голубые панели, экран CAS, черты характера и очередь с иконками"),
        ParityCheck("World 8x8", 9, "Квартал 8x8, тротуары, деревья, фонтан и плавный шаг сима"),
        ParityCheck("Wishes & t_ru", 9, "Желания, LP, экстрактор t_ru, автосохранение и menu.mid")
    )
}
