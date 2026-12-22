package com.bareminimumstudios.rootandremedy.apothecary

/** Alternating height and outer radius in model pixels, from foot to mouth. */
enum class Vessel(val capacity: Float, vararg val profile: Float) {
    // Bottle sections are square. A change of width forms a horizontal step at that height.
    HONEY(3.8f, 0f, 2.25f, 3.87f, 2.14f, 4.44f, 2.25f, 4.75f, 2.25f),
    TONIC(3.5f, 0f, 1.5f, 0.75f, 2.25f, 3f, 1.5f, 3.75f, 0.75f, 4.92f, 0.97f, 5.25f, 0.97f),
    ANTIDOTE(3.75f, 0f, 1f, 1f, 1.5f, 2f, 2f, 3f, 1.5f, 4f, 1f, 4.68f, 1.22f, 5f, 1.22f),
    SALVE(2f, 0f, 2.5f, 2f, 2.25f, 2.68f, 2.47f, 3f, 2.47f),
    OIL(4f, 0f, 1.75f, 2.5f, 1.25f, 3.5f, 0.75f, 5.67f, 0.97f, 6f, 0.97f),
    INFUSION(4f, 0f, 2f, 3.75f, 1.5f, 4.92f, 1.72f, 5.25f, 1.72f),
    SPIRIT(4.5f, 0f, 1.5f, 4.25f, 1f, 5.92f, 1.22f, 6.25f, 1.22f),
    TINCTURE(3.25f, 0f, 1.25f, 3.25f, 0.75f, 4.42f, 0.97f, 4.75f, 0.97f),
    BOILER(3f, 0f, 2.5f, 3.25f, 2f, 3.75f, 2.25f, 4f, 2.25f),
    RECEIVER(3.5f, 0f, 2f, 3.25f, 1.25f, 3.75f, 1f, 4.08f, 1f);

    // Measured from the landing surface. The hive tray occupies one model pixel.
    val nozzle get() = when (this) {
        HONEY -> 7.65f
        SPIRIT, TINCTURE -> 7.45f
        else -> 8.5f
    }
    val scale get() = when (this) {
        HONEY -> 1f
        SPIRIT, TINCTURE -> 0.72f
        else -> 0.91f
    }
    val lidHeight get() = when (this) {
        HONEY -> 0.87f
        SALVE -> 0.56f
        else -> 0.72f
    }

    companion object {
        fun forProduct(kind: String) = when (kind) {
            "honey_jar" -> HONEY
            "antidote" -> ANTIDOTE
            "oil" -> OIL
            "salve" -> SALVE
            "infusion" -> INFUSION
            "tincture" -> TINCTURE
            "spirit" -> SPIRIT
            else -> TONIC
        }
    }
}
