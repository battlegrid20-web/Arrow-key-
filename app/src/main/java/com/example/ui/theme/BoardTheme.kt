package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class BoardThemePalette(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val boardBg: Color,
    val dotColor: Color,
    val pathColor: Color,
    val accentColor: Color,
    val isFreeByDefault: Boolean
)

object BoardThemes {
    val all: List<BoardThemePalette> = listOf(
        BoardThemePalette(
            id = "cream_classic",
            nameEn = "Warm Cream",
            nameHi = "वॉर्म क्रीम",
            boardBg = Color(0xFFF4EBDD),
            dotColor = Color(0xFFD0BFA8),
            pathColor = Color(0xFF3D291E),
            accentColor = Color(0xFFC0763A),
            isFreeByDefault = true
        ),
        BoardThemePalette(
            id = "sage_forest",
            nameEn = "Sage Forest",
            nameHi = "सेज वन",
            boardBg = Color(0xFFEAF1E8),
            dotColor = Color(0xFFB5C9B2),
            pathColor = Color(0xFF233D2C),
            accentColor = Color(0xFF4D7E5D),
            isFreeByDefault = true
        ),
        BoardThemePalette(
            id = "ocean_mist",
            nameEn = "Ocean Mist",
            nameHi = "सागर धुंध",
            boardBg = Color(0xFFE8F0F4),
            dotColor = Color(0xFFB5C9D4),
            pathColor = Color(0xFF1D3549),
            accentColor = Color(0xFF3A7CA5),
            isFreeByDefault = false
        ),
        BoardThemePalette(
            id = "sunset_clay",
            nameEn = "Sunset Clay",
            nameHi = "संध्या मिट्टी",
            boardBg = Color(0xFFF8EAE2),
            dotColor = Color(0xFFD8BCB0),
            pathColor = Color(0xFF4E261C),
            accentColor = Color(0xFFD1603D),
            isFreeByDefault = false
        ),
        BoardThemePalette(
            id = "lavender_dusk",
            nameEn = "Lavender Calm",
            nameHi = "लैवेंडर शांत",
            boardBg = Color(0xFFF1EDF8),
            dotColor = Color(0xFFC6BCD9),
            pathColor = Color(0xFF34274E),
            accentColor = Color(0xFF7B4CE2),
            isFreeByDefault = false
        ),
        BoardThemePalette(
            id = "midnight_ink",
            nameEn = "Midnight Ink",
            nameHi = "रात्रि स्याही",
            boardBg = Color(0xFF1E1B18),
            dotColor = Color(0xFF473E35),
            pathColor = Color(0xFFF2E6D8),
            accentColor = Color(0xFFE08E45),
            isFreeByDefault = false
        )
    )

    fun byId(id: String): BoardThemePalette =
        all.firstOrNull { it.id == id } ?: all.first()
}
