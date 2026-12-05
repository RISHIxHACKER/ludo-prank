package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.game.PlayerColor

// Classic modern Ludo palette (exact user-requested colors)
val LudoRed = Color(0xFFE53935)
val LudoRedDark = Color(0xFFB71C1C)
val LudoRedLight = Color(0xFFFF8A80)

val LudoGreen = Color(0xFF43A047)
val LudoGreenDark = Color(0xFF1B5E20)
val LudoGreenLight = Color(0xFFA5D6A7)

val LudoYellow = Color(0xFFFDD835)
val LudoYellowDark = Color(0xFFC6A700)
val LudoYellowLight = Color(0xFFFFF59D)

val LudoBlue = Color(0xFF1E88E5)
val LudoBlueDark = Color(0xFF0D47A1)
val LudoBlueLight = Color(0xFF90CAF9)

// Tabletop & surface palette
val TableNavyDeep = Color(0xFF0E1B3D)
val TableNavyMid = Color(0xFF162A5A)
val TableNavyLight = Color(0xFF203B7A)
val TableCardSurface = Color(0xFF1C3268)
val TableCardBorder = Color(0xFF3957A0)

val BoardCream = Color(0xFFFFFDF7)
val BoardCellBorder = Color(0xFFB8C2D1)
val BoardFrameGold = Color(0xFFF5C542)
val BoardFrameWood = Color(0xFF2A3E73)
val SafeStarColor = Color(0xFF7B879B)

val AccentGold = Color(0xFFFFCA28)
val AccentGoldDark = Color(0xFFE09F1F)
val PureWhite = Color(0xFFFFFFFF)
val SoftCreamText = Color(0xFFF5F7FF)
val MutedBlueText = Color(0xFFB7C5E8)
val DicePipNavy = Color(0xFF1A2540)

fun PlayerColor.primaryColor(): Color = when (this) {
    PlayerColor.RED -> LudoRed
    PlayerColor.GREEN -> LudoGreen
    PlayerColor.YELLOW -> LudoYellow
    PlayerColor.BLUE -> LudoBlue
}

fun PlayerColor.darkColor(): Color = when (this) {
    PlayerColor.RED -> LudoRedDark
    PlayerColor.GREEN -> LudoGreenDark
    PlayerColor.YELLOW -> LudoYellowDark
    PlayerColor.BLUE -> LudoBlueDark
}

fun PlayerColor.lightColor(): Color = when (this) {
    PlayerColor.RED -> LudoRedLight
    PlayerColor.GREEN -> LudoGreenLight
    PlayerColor.YELLOW -> LudoYellowLight
    PlayerColor.BLUE -> LudoBlueLight
}

fun PlayerColor.onColor(): Color = when (this) {
    PlayerColor.YELLOW -> Color(0xFF2A2100)
    else -> PureWhite
}
