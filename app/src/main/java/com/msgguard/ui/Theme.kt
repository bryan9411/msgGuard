package com.msgguard.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

/** Green = safe, red = something to handle. Same meaning on the home header and the floating bubble. */
internal val Pine = Color(0xFF0B5D4B)
internal val Alarm = Color(0xFFC4231C)
internal val Amber = Color(0xFF9A5200)
internal val Cord = Color(0xFFF2B93B)

internal val BodySize = 20.sp
internal val TitleSize = 24.sp
internal val HeadlineSize = 34.sp

private val Colors = lightColorScheme(
    primary = Pine,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEFE6),
    onPrimaryContainer = Color(0xFF073D32),
    background = Color(0xFFF3F7F5),
    onBackground = Color(0xFF12211C),
    surface = Color(0xFFF3F7F5),
    onSurface = Color(0xFF12211C),
    onSurfaceVariant = Color(0xFF4D5E57),
    surfaceContainerLowest = Color.White,
    outline = Color(0xFF7C8D86),
    outlineVariant = Color(0xFFD3DDD8),
    error = Alarm,
)

@Composable
fun MsgGuardTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Colors, content = content)
