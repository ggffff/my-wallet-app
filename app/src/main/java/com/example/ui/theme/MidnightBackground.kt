package com.example.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// =========================================================================
// Premium Midnight Blue Banking Theme Palette
// Replaces completely black (#000000) with Deep Navy, Midnight Blue & Indigo
// =========================================================================
val MidnightNavyDark = Color(0xFF060D1E)       // Deepest background navy
val MidnightNavyMid = Color(0xFF09142E)        // Midnight blue mid-tone
val MidnightIndigoDepth = Color(0xFF0D183B)    // Subtle indigo atmospheric depth
val MidnightNavyBottom = Color(0xFF070E22)     // Grounded base navy

val MidnightCardSurface = Color(0xFF0F1E3D)    // Slightly lighter navy for cards
val MidnightCardElevated = Color(0xFF15284F)   // Elevated cards / chip containers
val MidnightCardBorder = Color(0xFF1E3566)     // Subtle crisp card outline
val MidnightCyanHighlight = Color(0xFF38BDF8)  // Subtle cyan highlight (non-aggressive)
val MidnightRoyalBlue = Color(0xFF2563EB)      // Classy fintech royal blue

private val LiteBackgroundColor = Color(0xFFF4F7FF)

/**
 * Sophisticated Premium Midnight Blue Theme Background for Dark Mode.
 *
 * Uses [Modifier.drawWithCache] so all brushes, paths, and strokes are allocated
 * once per layout size and reused across every scroll frame with zero GC pressure.
 */
fun Modifier.midnightAppBackground(isDark: Boolean): Modifier = this.then(
    if (isDark) {
        Modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val baseGradient = Brush.verticalGradient(
                colors = listOf(
                    MidnightNavyDark,
                    MidnightNavyMid,
                    MidnightIndigoDepth,
                    MidnightNavyBottom
                )
            )

            val topOrbBrush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF0284C7).copy(alpha = 0.14f),
                    Color(0xFF0052FE).copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = Offset(w * 0.86f, h * 0.12f),
                radius = (w * 0.65f).coerceAtLeast(1f)
            )

            onDrawBehind {
                drawRect(brush = baseGradient)
                drawRect(brush = topOrbBrush)
            }
        }
    } else {
        Modifier.drawWithCache {
            onDrawBehind {
                drawRect(LiteBackgroundColor)
            }
        }
    }
)
