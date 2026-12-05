package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core GSP Mart Brand Palette
val Slate950 = Color(0xFF020617)
val Slate900 = Color(0xFF0F172A)
val Slate800 = Color(0xFF1E293B)
val Slate700 = Color(0xFF334155)
val Slate500 = Color(0xFF64748B)
val Slate300 = Color(0xFFCBD5E1)
val Slate200 = Color(0xFFE2E8F0)
val Slate100 = Color(0xFFF1F5F9)
val Slate50 = Color(0xFFF8FAFC)

val Amber500 = Color(0xFFF59E0B)
val Amber400 = Color(0xFFFBBF24)
val Amber600 = Color(0xFFD97706)
val Amber100 = Color(0xFFFEF3C7)
val Amber50 = Color(0xFFFFFBEB)
val Amber950 = Color(0xFF451A03)

val Emerald600 = Color(0xFF059669)
val Emerald700 = Color(0xFF047857)
val Emerald100 = Color(0xFFD1FAE5)
val Emerald50 = Color(0xFFECFDF5)

val Ruby600 = Color(0xFFDC2626)
val Ruby700 = Color(0xFFB91C1C)
val Ruby100 = Color(0xFFFEE2E2)
val Ruby50 = Color(0xFFFEF2F2)

val Cobalt600 = Color(0xFF2563EB)
val Cobalt100 = Color(0xFFDBEAFE)
val Cobalt50 = Color(0xFFEFF6FF)

val PureWhite = Color(0xFFFFFFFF)

val StoreAccentSwatches = listOf(
    "#F59E0B" to Color(0xFFF59E0B), // Golden Amber (Default)
    "#10B981" to Color(0xFF10B981), // Fresh Emerald
    "#F97316" to Color(0xFFF97316), // Saffron Orange
    "#EF4444" to Color(0xFFEF4444), // Spice Ruby
    "#6366F1" to Color(0xFF6366F1), // Royal Indigo
    "#0D9488" to Color(0xFF0D9488), // Market Teal
)

fun parseAccentHex(hex: String): Color {
    return try {
        val clean = hex.removePrefix("#")
        if (clean.length == 6) {
            Color(android.graphics.Color.parseColor("#$clean"))
        } else {
            Amber500
        }
    } catch (_: Exception) {
        Amber500
    }
}
