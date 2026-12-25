package com.bareminimumstudios.rootandremedy.apothecary

object OilRules {
    val ailments = mapOf("frostbite" to 0x85dcef, "corrosive" to 0xb9dc50,
        "hemorrhagic" to 0xb13040, "repellent" to 0x709954)
    val arrowOnly = setOf("incendiary_arrow", "reinforced_arrow", "penetrating_arrow", "concussive", "echo")
    val arrowPercent = listOf("poison", "wither", "weakness", "slowness", "frostbite", "corrosive", "hemorrhagic")
        .associateWith { 50 } + arrowOnly.associateWith { 100 }
    val damage = mapOf("honing" to 2, "reinforced_arrow" to 3, "brine" to 5, "silverleaf" to 5)
    val arcane = mapOf(
        "concussive" to 2, "repulsion" to 2, "stormcaller" to 1, "returning" to 2,
        "torrent" to 2, "gravity" to 3, "sundering" to 3, "echo" to 2,
        "rejuvenating" to 2, "fortune" to 2
    )
    val names = arcane.keys + arrowPercent.keys + damage.keys + ailments.keys +
        setOf("preservative", "consecrated", "insecticidal", "incendiary")

    val strengths = names.associateWith { arcane[it] ?: 2 }

    fun remaining(charges: Int, arrows: Int) = (charges - arrows).coerceAtLeast(0)
    fun duration(ticks: Int, percent: Int) = (ticks * percent / 100).coerceIn(1, 72000)
}
