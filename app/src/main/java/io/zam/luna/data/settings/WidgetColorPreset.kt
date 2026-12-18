package io.zam.luna.data.settings

enum class WidgetColorPreset(val label: String, val argb: Long?) {
    AUTO("Auto", null),
    WHITE("White", 0xFFFFFFFF),
    ICE("Ice", 0xFF9CC7FF),
    LAVENDER("Lavender", 0xFFC7B8FF),
    CORAL("Coral", 0xFFFF9B82),
    MINT("Mint", 0xFF8BE5B5),
    GOLD("Gold", 0xFFFFD87A)
}
