package com.wakepc.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Self-contained crisp 24dp stroke vector icons for WakePC so we avoid heavy icon pack dependencies.
 */
object WakeIcons {

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 2f,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 2f,
        build: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = build
        )
    }

    val Power: ImageVector by lazy {
        strokeIcon("Power") {
            strokePath(2.2f) {
                moveTo(12f, 2.5f)
                lineTo(12f, 11.5f)
            }
            strokePath(2.2f) {
                moveTo(17.66f, 6.34f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6.34f, 6.34f)
            }
        }
    }

    val Add: ImageVector by lazy {
        strokeIcon("Add") {
            strokePath(2.2f) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            strokePath(2f) {
                moveTo(20f, 11f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18.2f, 16.2f)
            }
            strokePath(2f) {
                moveTo(20f, 5f)
                lineTo(20f, 11f)
                lineTo(14f, 11f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("Edit") {
            strokePath(1.9f) {
                moveTo(16.5f, 3.5f)
                lineTo(20.5f, 7.5f)
                lineTo(8f, 20f)
                lineTo(4f, 20f)
                lineTo(4f, 16f)
                close()
            }
            strokePath(1.9f) {
                moveTo(13.5f, 6.5f)
                lineTo(17.5f, 10.5f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        strokeIcon("Delete") {
            strokePath(1.9f) {
                moveTo(3f, 6f)
                lineTo(21f, 6f)
                moveTo(8f, 6f)
                lineTo(8f, 4f)
                lineTo(16f, 4f)
                lineTo(16f, 6f)
                moveTo(19f, 6f)
                lineTo(18f, 20f)
                lineTo(6f, 20f)
                lineTo(5f, 6f)
                moveTo(10f, 11f)
                lineTo(10f, 16f)
                moveTo(14f, 11f)
                lineTo(14f, 16f)
            }
        }
    }

    val Wifi: ImageVector by lazy {
        strokeIcon("Wifi") {
            strokePath(2f) {
                moveTo(2.5f, 8.8f)
                arcTo(14f, 14f, 0f, isMoreThanHalf = false, isPositiveArc = true, 21.5f, 8.8f)
            }
            strokePath(2f) {
                moveTo(6f, 12.5f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18f, 12.5f)
            }
            strokePath(2f) {
                moveTo(9.3f, 16f)
                arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.7f, 16f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 18.7f)
                arcTo(1.3f, 1.3f, 0f, true, true, 11.99f, 18.7f)
                close()
            }
        }
    }

    val WifiOff: ImageVector by lazy {
        strokeIcon("WifiOff") {
            strokePath(2f) {
                moveTo(2.5f, 8.8f)
                arcTo(14f, 14f, 0f, false, true, 8f, 6.2f)
                moveTo(13.5f, 5.7f)
                arcTo(14f, 14f, 0f, false, true, 21.5f, 8.8f)
                moveTo(6f, 12.5f)
                arcTo(9f, 9f, 0f, false, true, 10.5f, 10.7f)
                moveTo(15.5f, 11.2f)
                arcTo(9f, 9f, 0f, false, true, 18f, 12.5f)
                moveTo(9.3f, 16f)
                arcTo(4.5f, 4.5f, 0f, false, true, 14.7f, 16f)
                moveTo(3f, 3f)
                lineTo(21f, 21f)
            }
        }
    }

    val Desktop: ImageVector by lazy {
        strokeIcon("Desktop") {
            strokePath(1.9f) {
                moveTo(3f, 5f)
                lineTo(21f, 5f)
                lineTo(21f, 16f)
                lineTo(3f, 16f)
                close()
                moveTo(8f, 20f)
                lineTo(16f, 20f)
                moveTo(12f, 16f)
                lineTo(12f, 20f)
            }
        }
    }

    val StarOutline: ImageVector by lazy {
        strokeIcon("StarOutline") {
            strokePath(1.9f) {
                moveTo(12f, 3f)
                lineTo(14.8f, 8.7f)
                lineTo(21f, 9.6f)
                lineTo(16.5f, 14f)
                lineTo(17.6f, 20.2f)
                lineTo(12f, 17.3f)
                lineTo(6.4f, 20.2f)
                lineTo(7.5f, 14f)
                lineTo(3f, 9.6f)
                lineTo(9.2f, 8.7f)
                close()
            }
        }
    }

    val StarFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "StarFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                lineTo(14.8f, 8.7f)
                lineTo(21f, 9.6f)
                lineTo(16.5f, 14f)
                lineTo(17.6f, 20.2f)
                lineTo(12f, 17.3f)
                lineTo(6.4f, 20.2f)
                lineTo(7.5f, 14f)
                lineTo(3f, 9.6f)
                lineTo(9.2f, 8.7f)
                close()
            }
        }.build()
    }

    val Help: ImageVector by lazy {
        strokeIcon("Help") {
            strokePath(1.9f) {
                moveTo(12f, 2.5f)
                arcTo(9.5f, 9.5f, 0f, true, true, 11.99f, 2.5f)
                close()
            }
            strokePath(1.9f) {
                moveTo(9.3f, 9.4f)
                arcTo(2.7f, 2.7f, 0f, false, true, 14.7f, 9.4f)
                curveTo(14.7f, 11.3f, 12f, 11.6f, 12f, 13.6f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 16.4f)
                arcTo(1.1f, 1.1f, 0f, true, true, 11.99f, 16.4f)
                close()
            }
        }
    }

    val Radar: ImageVector by lazy {
        strokeIcon("Radar") {
            strokePath(1.9f) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                moveTo(12f, 7f)
                arcTo(5f, 5f, 0f, true, true, 7f, 12f)
                moveTo(12f, 12f)
                lineTo(18.4f, 5.6f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 10.6f)
                arcTo(1.4f, 1.4f, 0f, true, true, 11.99f, 10.6f)
                close()
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            strokePath(2f) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        strokeIcon("ChevronUp") {
            strokePath(2f) {
                moveTo(6f, 15f)
                lineTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }
    }

    val ImportExport: ImageVector by lazy {
        strokeIcon("ImportExport") {
            strokePath(1.9f) {
                // Up arrow (left)
                moveTo(8f, 19f)
                lineTo(8f, 5f)
                moveTo(4.5f, 8.5f)
                lineTo(8f, 5f)
                lineTo(11.5f, 8.5f)
                // Down arrow (right)
                moveTo(16f, 5f)
                lineTo(16f, 19f)
                moveTo(12.5f, 15.5f)
                lineTo(16f, 19f)
                lineTo(19.5f, 15.5f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload") {
            strokePath(1.9f) {
                moveTo(12f, 15f)
                lineTo(12f, 4f)
                moveTo(8f, 8f)
                lineTo(12f, 4f)
                lineTo(16f, 8f)
                moveTo(4f, 16f)
                lineTo(4f, 19f)
                lineTo(20f, 19f)
                lineTo(20f, 16f)
            }
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            strokePath(1.9f) {
                moveTo(12f, 4f)
                lineTo(12f, 15f)
                moveTo(8f, 11f)
                lineTo(12f, 15f)
                lineTo(16f, 11f)
                moveTo(4f, 16f)
                lineTo(4f, 19f)
                lineTo(20f, 19f)
                lineTo(20f, 16f)
            }
        }
    }
}
