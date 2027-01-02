// ui/theme/Shapes.kt
package com.quantum_prof.vtscansuite.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Generously rounded, circular, and capsule shapes used for everything inside Sentinel
 * (navigation bars intentionally remain flat full-width frosted surfaces).
 */
object VetoShapes {
    val Card = RoundedCornerShape(26.dp)
    val HeroCard = RoundedCornerShape(30.dp)
    val Sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 32.dp)
    val IconTile = RoundedCornerShape(50)
    val Input = RoundedCornerShape(22.dp)
    val Button = RoundedCornerShape(50)
    val Pill = RoundedCornerShape(50)
}
