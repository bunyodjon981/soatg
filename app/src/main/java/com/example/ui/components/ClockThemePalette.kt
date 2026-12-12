package com.example.ui.components

import androidx.compose.ui.graphics.Color
import com.example.data.ClockThemePreset
import com.example.ui.theme.AuroraAccent
import com.example.ui.theme.AuroraBg
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanBg
import com.example.ui.theme.CyberCyanGlow
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardTop
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberBg
import com.example.ui.theme.WarmAmberGlow

data class ClockVisualPalette(
    val background: Color,
    val secondaryBackground: Color,
    val digitColor: Color,
    val accentColor: Color,
    val glowColor: Color,
    val mutedColor: Color,
    val cardTopColor: Color,
    val cardBottomColor: Color,
    val cardBorderColor: Color,
    val swatchColor: Color,
    val useAuroraImage: Boolean = false
)

fun ClockThemePreset.toPalette(): ClockVisualPalette = when (this) {
    ClockThemePreset.OBSIDIAN -> ClockVisualPalette(
        background = ObsidianVoid,
        secondaryBackground = Color(0xFF0E131C),
        digitColor = CrispWhite,
        accentColor = CyberCyan,
        glowColor = Color(0x4038BDF8),
        mutedColor = MutedSlate,
        cardTopColor = ObsidianCardTop,
        cardBottomColor = ObsidianCard,
        cardBorderColor = ObsidianBorder,
        swatchColor = CrispWhite
    )
    ClockThemePreset.CYAN -> ClockVisualPalette(
        background = CyberCyanBg,
        secondaryBackground = Color(0xFF09162B),
        digitColor = Color(0xFFE0F2FE),
        accentColor = CyberCyan,
        glowColor = CyberCyanGlow.copy(alpha = 0.45f),
        mutedColor = Color(0xFF7DD3FC),
        cardTopColor = Color(0xFF0F2038),
        cardBottomColor = Color(0xFF0A172A),
        cardBorderColor = Color(0xFF1E3A5F),
        swatchColor = CyberCyan
    )
    ClockThemePreset.AMBER -> ClockVisualPalette(
        background = WarmAmberBg,
        secondaryBackground = Color(0xFF1A1107),
        digitColor = Color(0xFFFEF3C7),
        accentColor = WarmAmber,
        glowColor = WarmAmberGlow.copy(alpha = 0.45f),
        mutedColor = Color(0xFFFCD34D).copy(alpha = 0.78f),
        cardTopColor = Color(0xFF24170A),
        cardBottomColor = Color(0xFF1A1007),
        cardBorderColor = Color(0xFF452B11),
        swatchColor = WarmAmber
    )
    ClockThemePreset.EMERALD -> ClockVisualPalette(
        background = EmeraldBg,
        secondaryBackground = Color(0xFF071B14),
        digitColor = Color(0xFFD1FAE5),
        accentColor = EmeraldMint,
        glowColor = EmeraldGlow.copy(alpha = 0.45f),
        mutedColor = Color(0xFF6EE7B7),
        cardTopColor = Color(0xFF0B251B),
        cardBottomColor = Color(0xFF081C14),
        cardBorderColor = Color(0xFF134130),
        swatchColor = EmeraldMint
    )
    ClockThemePreset.AURORA -> ClockVisualPalette(
        background = AuroraBg,
        secondaryBackground = Color(0xFF09131C),
        digitColor = CrispWhite,
        accentColor = AuroraAccent,
        glowColor = AuroraAccent.copy(alpha = 0.4f),
        mutedColor = Color(0xFFA7F3D0),
        cardTopColor = Color(0xCC121B26),
        cardBottomColor = Color(0xCC0C131C),
        cardBorderColor = Color(0xFF25374A),
        swatchColor = AuroraAccent,
        useAuroraImage = true
    )
}
