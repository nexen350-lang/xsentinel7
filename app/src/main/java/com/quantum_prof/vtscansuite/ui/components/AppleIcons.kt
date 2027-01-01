package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Clean SF-Symbol-inspired rounded vector glyphs drawn with continuous curves,
 * rounded stroke caps, and balanced optical weight for a native iOS feel.
 */
object AppleIcons {

    val ShieldCheck: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleShieldCheck",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                curveTo(14.9f, 4.7f, 17.6f, 5.2f, 19.6f, 5.5f)
                curveTo(19.9f, 5.55f, 20.1f, 5.8f, 20.1f, 6.1f)
                verticalLineTo(11.1f)
                curveTo(20.1f, 16.0f, 16.9f, 19.7f, 12.25f, 21.3f)
                curveTo(12.08f, 21.36f, 11.92f, 21.36f, 11.75f, 21.3f)
                curveTo(7.1f, 19.7f, 3.9f, 16.0f, 3.9f, 11.1f)
                verticalLineTo(6.1f)
                curveTo(3.9f, 5.8f, 4.1f, 5.55f, 4.4f, 5.5f)
                curveTo(6.4f, 5.2f, 9.1f, 4.7f, 12f, 2.8f)
                close()
                moveTo(8.9f, 12.1f)
                lineTo(11.05f, 14.3f)
                lineTo(15.4f, 9.75f)
            }
        }.build()
    }

    val Shield: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleShield",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                curveTo(14.9f, 4.7f, 17.6f, 5.2f, 19.6f, 5.5f)
                curveTo(19.9f, 5.55f, 20.1f, 5.8f, 20.1f, 6.1f)
                verticalLineTo(11.1f)
                curveTo(20.1f, 16.0f, 16.9f, 19.7f, 12.25f, 21.3f)
                curveTo(12.08f, 21.36f, 11.92f, 21.36f, 11.75f, 21.3f)
                curveTo(7.1f, 19.7f, 3.9f, 16.0f, 3.9f, 11.1f)
                verticalLineTo(6.1f)
                curveTo(3.9f, 5.8f, 4.1f, 5.55f, 4.4f, 5.5f)
                curveTo(6.4f, 5.2f, 9.1f, 4.7f, 12f, 2.8f)
                close()
            }
        }.build()
    }

    val Link: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleLink",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.1f, 13.9f)
                curveTo(11.55f, 15.35f, 13.9f, 15.35f, 15.35f, 13.9f)
                lineTo(18.1f, 11.15f)
                curveTo(19.55f, 9.7f, 19.55f, 7.35f, 18.1f, 5.9f)
                curveTo(16.65f, 4.45f, 14.3f, 4.45f, 12.85f, 5.9f)
                lineTo(11.45f, 7.3f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.9f, 10.1f)
                curveTo(12.45f, 8.65f, 10.1f, 8.65f, 8.65f, 10.1f)
                lineTo(5.9f, 12.85f)
                curveTo(4.45f, 14.3f, 4.45f, 16.65f, 5.9f, 18.1f)
                curveTo(7.35f, 19.55f, 9.7f, 19.55f, 11.15f, 18.1f)
                lineTo(12.55f, 16.7f)
            }
        }.build()
    }

    val Document: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleDocument",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 3.2f)
                horizontalLineTo(13.6f)
                lineTo(18.5f, 8.1f)
                verticalLineTo(18.2f)
                curveTo(18.5f, 19.65f, 17.35f, 20.8f, 15.9f, 20.8f)
                horizontalLineTo(7.5f)
                curveTo(6.05f, 20.8f, 4.9f, 19.65f, 4.9f, 18.2f)
                verticalLineTo(5.8f)
                curveTo(4.9f, 4.35f, 6.05f, 3.2f, 7.5f, 3.2f)
                close()
                moveTo(13.3f, 3.5f)
                verticalLineTo(7.1f)
                curveTo(13.3f, 7.8f, 13.9f, 8.4f, 14.6f, 8.4f)
                horizontalLineTo(18.2f)
                moveTo(8.3f, 12.2f)
                horizontalLineTo(15.1f)
                moveTo(8.3f, 15.8f)
                horizontalLineTo(13.2f)
            }
        }.build()
    }

    val DocSearch: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleDocSearch",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.3f, 20.6f)
                horizontalLineTo(7.2f)
                curveTo(5.85f, 20.6f, 4.8f, 19.55f, 4.8f, 18.2f)
                verticalLineTo(5.6f)
                curveTo(4.8f, 4.25f, 5.85f, 3.2f, 7.2f, 3.2f)
                horizontalLineTo(13.0f)
                lineTo(17.6f, 7.8f)
                verticalLineTo(10.8f)
                moveTo(12.8f, 3.5f)
                verticalLineTo(6.9f)
                curveTo(12.8f, 7.6f, 13.35f, 8.15f, 14.05f, 8.15f)
                horizontalLineTo(17.3f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.4f, 14.9f)
                arcTo(2.75f, 2.75f, 0f, true, true, 11.9f, 14.9f)
                arcTo(2.75f, 2.75f, 0f, true, true, 17.4f, 14.9f)
                close()
                moveTo(16.7f, 16.95f)
                lineTo(19.6f, 19.85f)
            }
        }.build()
    }

    val AppsGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleAppsGrid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Top-left rounded tile
                moveTo(6.2f, 4.2f)
                horizontalLineTo(8.3f)
                curveTo(9.4f, 4.2f, 10.3f, 5.1f, 10.3f, 6.2f)
                verticalLineTo(8.3f)
                curveTo(10.3f, 9.4f, 9.4f, 10.3f, 8.3f, 10.3f)
                horizontalLineTo(6.2f)
                curveTo(5.1f, 10.3f, 4.2f, 9.4f, 4.2f, 8.3f)
                verticalLineTo(6.2f)
                curveTo(4.2f, 5.1f, 5.1f, 4.2f, 6.2f, 4.2f)
                close()
                // Top-right rounded tile
                moveTo(15.7f, 4.2f)
                horizontalLineTo(17.8f)
                curveTo(18.9f, 4.2f, 19.8f, 5.1f, 19.8f, 6.2f)
                verticalLineTo(8.3f)
                curveTo(19.8f, 9.4f, 18.9f, 10.3f, 17.8f, 10.3f)
                horizontalLineTo(15.7f)
                curveTo(14.6f, 10.3f, 13.7f, 9.4f, 13.7f, 8.3f)
                verticalLineTo(6.2f)
                curveTo(13.7f, 5.1f, 14.6f, 4.2f, 15.7f, 4.2f)
                close()
                // Bottom-left rounded tile
                moveTo(6.2f, 13.7f)
                horizontalLineTo(8.3f)
                curveTo(9.4f, 13.7f, 10.3f, 14.6f, 10.3f, 15.7f)
                verticalLineTo(17.8f)
                curveTo(10.3f, 18.9f, 9.4f, 19.8f, 8.3f, 19.8f)
                horizontalLineTo(6.2f)
                curveTo(5.1f, 19.8f, 4.2f, 18.9f, 4.2f, 17.8f)
                verticalLineTo(15.7f)
                curveTo(4.2f, 14.6f, 5.1f, 13.7f, 6.2f, 13.7f)
                close()
                // Bottom-right rounded tile
                moveTo(15.7f, 13.7f)
                horizontalLineTo(17.8f)
                curveTo(18.9f, 13.7f, 19.8f, 14.6f, 19.8f, 15.7f)
                verticalLineTo(17.8f)
                curveTo(19.8f, 18.9f, 18.9f, 19.8f, 17.8f, 19.8f)
                horizontalLineTo(15.7f)
                curveTo(14.6f, 19.8f, 13.7f, 18.9f, 13.7f, 17.8f)
                verticalLineTo(15.7f)
                curveTo(13.7f, 14.6f, 14.6f, 13.7f, 15.7f, 13.7f)
                close()
            }
        }.build()
    }

    val WifiSlash: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleWifiSlash",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.2f, 9.0f)
                curveTo(5.6f, 6.85f, 8.7f, 5.6f, 12.0f, 5.6f)
                curveTo(15.3f, 5.6f, 18.4f, 6.85f, 20.8f, 9.0f)
                moveTo(6.3f, 12.3f)
                curveTo(7.9f, 10.9f, 9.9f, 10.1f, 12.0f, 10.1f)
                curveTo(14.1f, 10.1f, 16.1f, 10.9f, 17.7f, 12.3f)
                moveTo(9.4f, 15.5f)
                curveTo(10.15f, 14.85f, 11.05f, 14.5f, 12.0f, 14.5f)
                curveTo(12.95f, 14.5f, 13.85f, 14.85f, 14.6f, 15.5f)
                moveTo(4.0f, 4.0f)
                lineTo(20.0f, 20.0f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.2f, 18.6f)
                arcTo(1.2f, 1.2f, 0f, true, true, 10.8f, 18.6f)
                arcTo(1.2f, 1.2f, 0f, true, true, 13.2f, 18.6f)
                close()
            }
        }.build()
    }

    val Radar: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleRadar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.4f, 12.0f)
                arcTo(8.4f, 8.4f, 0f, true, true, 3.6f, 12.0f)
                arcTo(8.4f, 8.4f, 0f, true, true, 20.4f, 12.0f)
                close()
                moveTo(16.6f, 12.0f)
                arcTo(4.6f, 4.6f, 0f, true, true, 7.4f, 12.0f)
                arcTo(4.6f, 4.6f, 0f, true, true, 16.6f, 12.0f)
                close()
                moveTo(12.0f, 12.0f)
                lineTo(17.7f, 6.3f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.3f, 12.0f)
                arcTo(1.3f, 1.3f, 0f, true, true, 10.7f, 12.0f)
                arcTo(1.3f, 1.3f, 0f, true, true, 13.3f, 12.0f)
                close()
            }
        }.build()
    }

    val LockOpen: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleLockOpen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.4f, 10.8f)
                horizontalLineTo(16.6f)
                curveTo(18.1f, 10.8f, 19.3f, 12.0f, 19.3f, 13.5f)
                verticalLineTo(18.0f)
                curveTo(19.3f, 19.5f, 18.1f, 20.7f, 16.6f, 20.7f)
                horizontalLineTo(7.4f)
                curveTo(5.9f, 20.7f, 4.7f, 19.5f, 4.7f, 18.0f)
                verticalLineTo(13.5f)
                curveTo(4.7f, 12.0f, 5.9f, 10.8f, 7.4f, 10.8f)
                close()
                moveTo(8.3f, 10.8f)
                verticalLineTo(7.4f)
                curveTo(8.3f, 5.2f, 10.0f, 3.5f, 12.2f, 3.5f)
                curveTo(14.1f, 3.5f, 15.6f, 4.8f, 16.0f, 6.6f)
            }
        }.build()
    }

    val HistoryClock: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleHistoryClock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.2f, 12.0f)
                arcTo(8.2f, 8.2f, 0f, true, true, 3.8f, 12.0f)
                arcTo(8.2f, 8.2f, 0f, true, true, 20.2f, 12.0f)
                close()
                moveTo(12.0f, 7.6f)
                verticalLineTo(12.2f)
                lineTo(15.2f, 14.1f)
            }
        }.build()
    }

    val Sliders: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleSliders",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.0f, 7.2f)
                horizontalLineTo(11.4f)
                moveTo(16.6f, 7.2f)
                horizontalLineTo(20.0f)
                moveTo(16.6f, 7.2f)
                arcTo(2.6f, 2.6f, 0f, true, true, 11.4f, 7.2f)
                arcTo(2.6f, 2.6f, 0f, true, true, 16.6f, 7.2f)
                close()

                moveTo(4.0f, 16.8f)
                horizontalLineTo(7.4f)
                moveTo(12.6f, 16.8f)
                horizontalLineTo(20.0f)
                moveTo(12.6f, 16.8f)
                arcTo(2.6f, 2.6f, 0f, true, true, 7.4f, 16.8f)
                arcTo(2.6f, 2.6f, 0f, true, true, 12.6f, 16.8f)
                close()
            }
        }.build()
    }

    val BackChevron: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleBackChevron",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.15f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.8f, 5.4f)
                lineTo(8.4f, 12.0f)
                lineTo(14.8f, 18.6f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleChevronRight",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.4f, 6.2f)
                lineTo(15.2f, 12.0f)
                lineTo(9.4f, 17.8f)
            }
        }.build()
    }

    val Key: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleKey",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.2f, 9.8f)
                arcTo(3.9f, 3.9f, 0f, true, true, 4.4f, 9.8f)
                arcTo(3.9f, 3.9f, 0f, true, true, 12.2f, 9.8f)
                close()
                moveTo(11.6f, 12.0f)
                lineTo(19.6f, 18.0f)
                moveTo(16.9f, 16.0f)
                lineTo(15.2f, 18.2f)
            }
        }.build()
    }

    val Globe: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleGlobe",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.4f, 12.0f)
                arcTo(8.4f, 8.4f, 0f, true, true, 3.6f, 12.0f)
                arcTo(8.4f, 8.4f, 0f, true, true, 20.4f, 12.0f)
                close()
                moveTo(4.1f, 12.0f)
                horizontalLineTo(19.9f)
                moveTo(12.0f, 3.6f)
                curveTo(14.7f, 6.2f, 14.7f, 17.8f, 12.0f, 20.4f)
                moveTo(12.0f, 3.6f)
                curveTo(9.3f, 6.2f, 9.3f, 17.8f, 12.0f, 20.4f)
            }
        }.build()
    }

    val Eye: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleEye",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.9f, 12.0f)
                curveTo(5.1f, 7.8f, 8.3f, 5.9f, 12.0f, 5.9f)
                curveTo(15.7f, 5.9f, 18.9f, 7.8f, 21.1f, 12.0f)
                curveTo(18.9f, 16.2f, 15.7f, 18.1f, 12.0f, 18.1f)
                curveTo(8.3f, 18.1f, 5.1f, 16.2f, 2.9f, 12.0f)
                close()
                moveTo(14.7f, 12.0f)
                arcTo(2.7f, 2.7f, 0f, true, true, 9.3f, 12.0f)
                arcTo(2.7f, 2.7f, 0f, true, true, 14.7f, 12.0f)
                close()
            }
        }.build()
    }

    val Upload: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleUpload",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.0f, 14.8f)
                verticalLineTo(4.2f)
                moveTo(8.2f, 8.0f)
                lineTo(12.0f, 4.2f)
                lineTo(15.8f, 8.0f)
                moveTo(5.0f, 13.8f)
                verticalLineTo(17.5f)
                curveTo(5.0f, 19.0f, 6.2f, 20.2f, 7.7f, 20.2f)
                horizontalLineTo(16.3f)
                curveTo(17.8f, 20.2f, 19.0f, 19.0f, 19.0f, 17.5f)
                verticalLineTo(13.8f)
            }
        }.build()
    }

    val Sparkle: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleSparkle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.0f, 2.5f)
                curveTo(12.6f, 8.3f, 15.7f, 11.4f, 21.5f, 12.0f)
                curveTo(15.7f, 12.6f, 12.6f, 15.7f, 12.0f, 21.5f)
                curveTo(11.4f, 15.7f, 8.3f, 12.6f, 2.5f, 12.0f)
                curveTo(8.3f, 11.4f, 11.4f, 8.3f, 12.0f, 2.5f)
                close()
            }
        }.build()
    }

    val BubbleText: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleBubbleText",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.4f, 4.4f)
                horizontalLineTo(17.6f)
                curveTo(19.3f, 4.4f, 20.6f, 5.7f, 20.6f, 7.4f)
                verticalLineTo(13.6f)
                curveTo(20.6f, 15.3f, 19.3f, 16.6f, 17.6f, 16.6f)
                horizontalLineTo(10.5f)
                lineTo(6.0f, 20.0f)
                verticalLineTo(16.6f)
                curveTo(4.5f, 16.4f, 3.4f, 15.1f, 3.4f, 13.6f)
                verticalLineTo(7.4f)
                curveTo(3.4f, 5.7f, 4.7f, 4.4f, 6.4f, 4.4f)
                close()
                moveTo(8.2f, 9.2f)
                horizontalLineTo(15.8f)
                moveTo(8.2f, 12.4f)
                horizontalLineTo(13.1f)
            }
        }.build()
    }

    val Info: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleInfo",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.4f, 12.0f)
                arcTo(8.4f, 8.4f, 0f, true, true, 3.6f, 12.0f)
                arcTo(8.4f, 8.4f, 0f, true, true, 20.4f, 12.0f)
                close()
                moveTo(12.0f, 11.2f)
                verticalLineTo(16.2f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.1f, 8.0f)
                arcTo(1.1f, 1.1f, 0f, true, true, 10.9f, 8.0f)
                arcTo(1.1f, 1.1f, 0f, true, true, 13.1f, 8.0f)
                close()
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleSearch",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.95f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.6f, 10.7f)
                arcTo(5.9f, 5.9f, 0f, true, true, 4.8f, 10.7f)
                arcTo(5.9f, 5.9f, 0f, true, true, 16.6f, 10.7f)
                close()
                moveTo(15.1f, 15.1f)
                lineTo(19.8f, 19.8f)
            }
        }.build()
    }

    val ArchiveBox: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppleArchiveBox",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Rounded top lid
                moveTo(5.0f, 4.4f)
                horizontalLineTo(19.0f)
                curveTo(20.1f, 4.4f, 21.0f, 5.3f, 21.0f, 6.4f)
                verticalLineTo(7.4f)
                curveTo(21.0f, 8.5f, 20.1f, 9.4f, 19.0f, 9.4f)
                horizontalLineTo(5.0f)
                curveTo(3.9f, 9.4f, 3.0f, 8.5f, 3.0f, 7.4f)
                verticalLineTo(6.4f)
                curveTo(3.0f, 5.3f, 3.9f, 4.4f, 5.0f, 4.4f)
                close()
                // Rounded box body
                moveTo(5.0f, 9.4f)
                verticalLineTo(17.2f)
                curveTo(5.0f, 18.8f, 6.3f, 20.0f, 7.8f, 20.0f)
                horizontalLineTo(16.2f)
                curveTo(17.7f, 20.0f, 19.0f, 18.8f, 19.0f, 17.2f)
                verticalLineTo(9.4f)
                // Extract arrow down inside box
                moveTo(12.0f, 12.1f)
                verticalLineTo(16.7f)
                moveTo(9.6f, 14.4f)
                lineTo(12.0f, 16.8f)
                lineTo(14.4f, 14.4f)
            }
        }.build()
    }
}

/**
 * Circular Apple-style icon badge with optional subtle glass rim.
 */
@Composable
fun AppleCircleIconBadge(
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    borderColor: Color = Color.White.copy(alpha = 0.09f)
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .border(0.6.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}
