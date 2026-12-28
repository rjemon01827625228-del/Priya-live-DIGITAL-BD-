package com.example.admin.ui

import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

object AdminColors {
    // Pure White Theme Base
    val Background = Color(0xFFFFFFFF)
    val SurfaceCard = Color(0xFFF8FAFC)
    val SurfaceElevated = Color(0xFFF1F5F9)
    val SurfaceBorder = Color(0xFFCBD5E1)

    // Primary Accents (High contrast on white surfaces)
    val Gold = Color(0xFFB45309)
    val GoldBright = Color(0xFFF59E0B)
    val GoldDark = Color(0xFF92400E)
    val Purple = Color(0xFF6D28D9)
    val PurpleLight = Color(0xFF8B5CF6)
    val PurpleDark = Color(0xFF4C1D95)

    // Priya Live Accents
    val Cyan = Color(0xFF0284C7)
    val Pink = Color(0xFFDB2777)
    val Emerald = Color(0xFF059669)
    val CoralRed = Color(0xFFDC2626)
    val WarningAmber = Color(0xFFD97706)

    // Text & Grayscale (Dark readable ink on white)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)
    val Divider = Color(0xFFE2E8F0)

    fun readableRoleColor(badgeColorHex: Long): Color {
        return lerp(Color(badgeColorHex), TextPrimary, 0.35f)
    }
}

val AdminWhiteColorScheme = lightColorScheme(
    primary = AdminColors.Purple,
    onPrimary = Color.White,
    secondary = AdminColors.Cyan,
    onSecondary = Color.White,
    tertiary = AdminColors.Gold,
    background = AdminColors.Background,
    onBackground = AdminColors.TextPrimary,
    surface = AdminColors.SurfaceCard,
    onSurface = AdminColors.TextPrimary,
    surfaceVariant = AdminColors.SurfaceElevated,
    onSurfaceVariant = AdminColors.TextSecondary,
    outline = AdminColors.SurfaceBorder,
    error = AdminColors.CoralRed,
    onError = Color.White
)

@Composable
fun AdminPanelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminWhiteColorScheme,
        content = content
    )
}

@Composable
fun adminOutlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AdminColors.TextPrimary,
    unfocusedTextColor = AdminColors.TextPrimary,
    disabledTextColor = AdminColors.TextMuted,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = AdminColors.Purple,
    unfocusedBorderColor = AdminColors.SurfaceBorder,
    focusedLabelColor = AdminColors.Purple,
    unfocusedLabelColor = AdminColors.TextSecondary,
    focusedPlaceholderColor = AdminColors.TextMuted,
    unfocusedPlaceholderColor = AdminColors.TextMuted,
    cursorColor = AdminColors.Purple
)

@Composable
fun adminFilterChipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = Color.White,
    labelColor = AdminColors.TextPrimary,
    selectedContainerColor = AdminColors.Purple,
    selectedLabelColor = Color.White,
    selectedLeadingIconColor = Color.White
)

@Composable
fun adminSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = AdminColors.Emerald,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = AdminColors.SurfaceBorder,
    uncheckedBorderColor = AdminColors.TextMuted
)
