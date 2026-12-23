package com.example.theme

import android.graphics.Typeface
import org.json.JSONObject

enum class KeyShapeStyle(val id: String, val label: String) {
    ROUNDED("rounded", "Rounded"),
    PILL("pill", "Pill"),
    SHARP("sharp", "Sharp"),
    SOFT_3D("soft_3d", "3D Cap"),
    OUTLINE("outline", "Outline");

    companion object {
        fun fromId(id: String?): KeyShapeStyle =
            entries.firstOrNull { it.id == id } ?: SOFT_3D
    }
}

enum class KeyFontStyle(val id: String, val label: String) {
    SANS("sans", "Sans"),
    DISPLAY("display", "Bold"),
    MONO("mono", "Mono"),
    SERIF("serif", "Serif");

    fun toTypeface(): Typeface = when (this) {
        SANS -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        DISPLAY -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        SERIF -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }

    companion object {
        fun fromId(id: String?): KeyFontStyle =
            entries.firstOrNull { it.id == id } ?: SANS
    }
}

data class MathraThemeConfig(
    val id: String,
    val name: String,
    val backgroundStartArgb: Int,
    val backgroundEndArgb: Int,
    val toolbarBgArgb: Int,
    val keyFillArgb: Int,
    val specialKeyFillArgb: Int,
    val keyBorderArgb: Int,
    val keyTextArgb: Int,
    val accentArgb: Int,
    val keyShape: KeyShapeStyle = KeyShapeStyle.SOFT_3D,
    val keyFont: KeyFontStyle = KeyFontStyle.SANS,
    val cornerRadiusDp: Float = 8f,
    val elevation3DDp: Float = 3.5f,
    val isBuiltIn: Boolean = false,
) {
    fun toJsonString(): String = JSONObject().apply {
        put("format", "mathra_theme_v1")
        put("id", id)
        put("name", name)
        put("bgStart", backgroundStartArgb)
        put("bgEnd", backgroundEndArgb)
        put("toolbarBg", toolbarBgArgb)
        put("keyFill", keyFillArgb)
        put("specialKeyFill", specialKeyFillArgb)
        put("keyBorder", keyBorderArgb)
        put("keyText", keyTextArgb)
        put("accent", accentArgb)
        put("keyShape", keyShape.id)
        put("keyFont", keyFont.id)
        put("cornerRadiusDp", cornerRadiusDp.toDouble())
        put("elevation3DDp", elevation3DDp.toDouble())
    }.toString(2)

    companion object {
        fun fromJsonString(raw: String, overrideId: String? = null): Result<MathraThemeConfig> = runCatching {
            val obj = JSONObject(raw.trim())
            val name = obj.optString("name", "Imported Theme").ifBlank { "Imported Theme" }
            MathraThemeConfig(
                id = overrideId ?: obj.optString("id", "custom_${System.currentTimeMillis()}").ifBlank { "custom_${System.currentTimeMillis()}" },
                name = name.take(40),
                backgroundStartArgb = obj.getInt("bgStart"),
                backgroundEndArgb = obj.getInt("bgEnd"),
                toolbarBgArgb = obj.optInt("toolbarBg", obj.getInt("bgStart")),
                keyFillArgb = obj.getInt("keyFill"),
                specialKeyFillArgb = obj.optInt("specialKeyFill", obj.getInt("keyFill")),
                keyBorderArgb = obj.getInt("keyBorder"),
                keyTextArgb = obj.getInt("keyText"),
                accentArgb = obj.getInt("accent"),
                keyShape = KeyShapeStyle.fromId(obj.optString("keyShape")),
                keyFont = KeyFontStyle.fromId(obj.optString("keyFont")),
                cornerRadiusDp = obj.optDouble("cornerRadiusDp", 8.0).toFloat().coerceIn(0f, 22f),
                elevation3DDp = obj.optDouble("elevation3DDp", 3.5).toFloat().coerceIn(0f, 8f),
                isBuiltIn = false,
            )
        }

        val OBSIDIAN_CYBER = MathraThemeConfig(
            id = "obsidian_cyber",
            name = "Obsidian Cyber",
            backgroundStartArgb = 0xFF0B0E17.toInt(),
            backgroundEndArgb = 0xFF080A10.toInt(),
            toolbarBgArgb = 0xFF0F1320.toInt(),
            keyFillArgb = 0xFF151B2A.toInt(),
            specialKeyFillArgb = 0xFF1D2539.toInt(),
            keyBorderArgb = 0xFF2B3754.toInt(),
            keyTextArgb = 0xFFEDF2FA.toInt(),
            accentArgb = 0xFF00E5FF.toInt(),
            keyShape = KeyShapeStyle.SOFT_3D,
            keyFont = KeyFontStyle.SANS,
            cornerRadiusDp = 9f,
            elevation3DDp = 3.5f,
            isBuiltIn = true,
        )

        val AURORA_GLASS = MathraThemeConfig(
            id = "aurora_glass",
            name = "Aurora Glass",
            backgroundStartArgb = 0xFF091B24.toInt(),
            backgroundEndArgb = 0xFF0A1021.toInt(),
            toolbarBgArgb = 0xFF0D222D.toInt(),
            keyFillArgb = 0xFF15303F.toInt(),
            specialKeyFillArgb = 0xFF1C3F52.toInt(),
            keyBorderArgb = 0xFF3E7A93.toInt(),
            keyTextArgb = 0xFFE8FAFF.toInt(),
            accentArgb = 0xFF26E096.toInt(),
            keyShape = KeyShapeStyle.PILL,
            keyFont = KeyFontStyle.SANS,
            cornerRadiusDp = 14f,
            elevation3DDp = 2f,
            isBuiltIn = true,
        )

        val MIDNIGHT_GOLD = MathraThemeConfig(
            id = "midnight_gold",
            name = "Midnight Gold",
            backgroundStartArgb = 0xFF100E0C.toInt(),
            backgroundEndArgb = 0xFF070605.toInt(),
            toolbarBgArgb = 0xFF17130E.toInt(),
            keyFillArgb = 0xFF211C15.toInt(),
            specialKeyFillArgb = 0xFF2E261A.toInt(),
            keyBorderArgb = 0xFF634E29.toInt(),
            keyTextArgb = 0xFFFFF3DC.toInt(),
            accentArgb = 0xFFFFB300.toInt(),
            keyShape = KeyShapeStyle.SHARP,
            keyFont = KeyFontStyle.SERIF,
            cornerRadiusDp = 4f,
            elevation3DDp = 4.5f,
            isBuiltIn = true,
        )

        val SAKURA_PULSE = MathraThemeConfig(
            id = "sakura_pulse",
            name = "Sakura Pulse",
            backgroundStartArgb = 0xFF1F1020.toInt(),
            backgroundEndArgb = 0xFF120914.toInt(),
            toolbarBgArgb = 0xFF29142A.toInt(),
            keyFillArgb = 0xFF351D37.toInt(),
            specialKeyFillArgb = 0xFF472348.toInt(),
            keyBorderArgb = 0xFF7D3B77.toInt(),
            keyTextArgb = 0xFFFFECF7.toInt(),
            accentArgb = 0xFFFF2E97.toInt(),
            keyShape = KeyShapeStyle.ROUNDED,
            keyFont = KeyFontStyle.DISPLAY,
            cornerRadiusDp = 11f,
            elevation3DDp = 3f,
            isBuiltIn = true,
        )

        val MINIMAL_LIGHT = MathraThemeConfig(
            id = "minimal_light",
            name = "Minimal Light",
            backgroundStartArgb = 0xFFE9EEF5.toInt(),
            backgroundEndArgb = 0xFFDDE4EE.toInt(),
            toolbarBgArgb = 0xFFF3F6FA.toInt(),
            keyFillArgb = 0xFFFFFFFF.toInt(),
            specialKeyFillArgb = 0xFFD2DCEB.toInt(),
            keyBorderArgb = 0xFFBCC8DA.toInt(),
            keyTextArgb = 0xFF111827.toInt(),
            accentArgb = 0xFF0077B6.toInt(),
            keyShape = KeyShapeStyle.SOFT_3D,
            keyFont = KeyFontStyle.SANS,
            cornerRadiusDp = 8f,
            elevation3DDp = 3f,
            isBuiltIn = true,
        )

        val EMERALD_MATRIX = MathraThemeConfig(
            id = "emerald_matrix",
            name = "Emerald Matrix",
            backgroundStartArgb = 0xFF06130E.toInt(),
            backgroundEndArgb = 0xFF020906.toInt(),
            toolbarBgArgb = 0xFF091C14.toInt(),
            keyFillArgb = 0xFF0D251B.toInt(),
            specialKeyFillArgb = 0xFF123325.toInt(),
            keyBorderArgb = 0xFF26E096.toInt(),
            keyTextArgb = 0xFFD8FFE9.toInt(),
            accentArgb = 0xFF26E096.toInt(),
            keyShape = KeyShapeStyle.OUTLINE,
            keyFont = KeyFontStyle.MONO,
            cornerRadiusDp = 6f,
            elevation3DDp = 1.5f,
            isBuiltIn = true,
        )

        val builtInThemes: List<MathraThemeConfig> = listOf(
            OBSIDIAN_CYBER,
            AURORA_GLASS,
            MIDNIGHT_GOLD,
            SAKURA_PULSE,
            MINIMAL_LIGHT,
            EMERALD_MATRIX,
        )
    }
}
