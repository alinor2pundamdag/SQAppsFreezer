package com.sqappsfreezer.theme

/** The 4 glassy nav styles from the reference video "Glassy Navigation Tabs V5". */
enum class GlassyNavVariant(val id: String, val title: String, val blurb: String) {
    NEON_WAVE("V1_NEON_WAVE", "Neon Wave", "Dark glass pill with a neon-green liquid wave on the active tab."),
    SPOTLIGHT("V2_SPOTLIGHT", "Spotlight", "Dark glass pill with a green spotlight glow under the active tab."),
    BUBBLE_NOTCH("V3_BUBBLE_NOTCH", "Bubble Notch", "Dark glass pill with a raised bubble + notch for the active tab."),
    FROSTED_LIGHT("V4_FROSTED_LIGHT", "Frosted Light", "Light cream glass pill with a small dot under the active tab.");

    companion object {
        fun fromId(id: String?): GlassyNavVariant =
            entries.firstOrNull { it.id == id } ?: NEON_WAVE
    }
}

/** App-wide theme mode. Both are glassy; Classic keeps the old sci-fi accents. */
enum class ThemeMode(val id: String, val title: String) {
    GLASSY("GLASSY", "Glassy"),
    CLASSIC("CLASSIC", "Classic (sci-fi accents)");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: GLASSY
    }
}
