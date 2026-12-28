package com.shouji.notes.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** A compact, hand-drawn line icon set so the app keeps one visual voice. */
object ShoujiIcons {
    val ArrowLeft: ImageVector by lazy { stroke("ArrowLeft") { moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 18f); lineTo(5f, 12f); lineTo(11f, 6f) } }
    val Plus: ImageVector by lazy { stroke("Plus") { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) } }
    val Close: ImageVector by lazy { stroke("Close") { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) } }
    val Check: ImageVector by lazy { stroke("Check") { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) } }
    val ChevronRight: ImageVector by lazy { stroke("ChevronRight") { moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f) } }
    val ChevronDown: ImageVector by lazy { stroke("ChevronDown") { moveTo(6f, 9.5f); lineTo(12f, 15.5f); lineTo(18f, 9.5f) } }
    val MyLocation: ImageVector by lazy {
        stroke("MyLocation") {
            circle(12f, 12f, 6.6f)
            circle(12f, 12f, 2.3f)
            line(12f, 2.5f, 12f, 5f); line(12f, 19f, 12f, 21.5f)
            line(2.5f, 12f, 5f, 12f); line(19f, 12f, 21.5f, 12f)
        }
    }
    val MapPin: ImageVector by lazy {
        stroke("MapPin") {
            moveTo(12f, 21f)
            curveTo(9.2f, 17.4f, 5f, 13.8f, 5f, 9.6f)
            curveTo(5f, 5.7f, 8f, 3f, 12f, 3f)
            curveTo(16f, 3f, 19f, 5.7f, 19f, 9.6f)
            curveTo(19f, 13.8f, 14.8f, 17.4f, 12f, 21f)
            close()
            circle(12f, 9.6f, 2.4f)
        }
    }
    val Search: ImageVector by lazy {
        stroke("Search") {
            circle(10.8f, 10.8f, 6.6f)
            line(15.7f, 15.7f, 20.2f, 20.2f)
        }
    }
    val Tune: ImageVector by lazy {
        stroke("Tune") {
            line(4f, 6.5f, 20f, 6.5f); circle(9f, 6.5f, 2.2f)
            line(4f, 12f, 20f, 12f); circle(15.4f, 12f, 2.2f)
            line(4f, 17.5f, 20f, 17.5f); circle(7.6f, 17.5f, 2.2f)
        }
    }
    val Heart: ImageVector by lazy {
        stroke("Heart") {
            moveTo(12f, 20.2f)
            curveTo(10.4f, 18.9f, 3.8f, 14.2f, 3.8f, 8.9f)
            curveTo(3.8f, 6.1f, 6f, 4f, 8.7f, 4f)
            curveTo(10.2f, 4f, 11.4f, 4.7f, 12f, 5.9f)
            curveTo(12.6f, 4.7f, 13.8f, 4f, 15.3f, 4f)
            curveTo(18f, 4f, 20.2f, 6.1f, 20.2f, 8.9f)
            curveTo(20.2f, 14.2f, 13.6f, 18.9f, 12f, 20.2f)
            close()
        }
    }
    val HeartFilled: ImageVector by lazy {
        ImageVector.Builder("HeartFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 20.5f)
                curveTo(10.4f, 19.2f, 3.6f, 14.4f, 3.6f, 8.9f)
                curveTo(3.6f, 6f, 5.9f, 3.8f, 8.7f, 3.8f)
                curveTo(10.2f, 3.8f, 11.4f, 4.5f, 12f, 5.7f)
                curveTo(12.6f, 4.5f, 13.8f, 3.8f, 15.3f, 3.8f)
                curveTo(18.1f, 3.8f, 20.4f, 6f, 20.4f, 8.9f)
                curveTo(20.4f, 14.4f, 13.6f, 19.2f, 12f, 20.5f)
                close()
            }
        }.build()
    }
    val More: ImageVector by lazy {
        ImageVector.Builder("More", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                circle(5.2f, 12f, 1.7f); circle(12f, 12f, 1.7f); circle(18.8f, 12f, 1.7f)
            }
        }.build()
    }
    val Sparkles: ImageVector by lazy {
        ImageVector.Builder("Sparkles", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10.2f, 3.4f)
                curveTo(10.7f, 7.2f, 12.4f, 8.9f, 16.2f, 9.4f)
                curveTo(12.4f, 9.9f, 10.7f, 11.6f, 10.2f, 15.4f)
                curveTo(9.7f, 11.6f, 8f, 9.9f, 4.2f, 9.4f)
                curveTo(8f, 8.9f, 9.7f, 7.2f, 10.2f, 3.4f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(18.2f, 14f)
                curveTo(18.5f, 16.1f, 19.4f, 17f, 21.5f, 17.3f)
                curveTo(19.4f, 17.6f, 18.5f, 18.5f, 18.2f, 20.6f)
                curveTo(17.9f, 18.5f, 17f, 17.6f, 14.9f, 17.3f)
                curveTo(17f, 17f, 17.9f, 16.1f, 18.2f, 14f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                circle(19.1f, 5.4f, 1.15f)
            }
        }.build()
    }
    val Image: ImageVector by lazy {
        stroke("Image") {
            roundRect(3.3f, 4.4f, 20.7f, 19.6f, 3.3f)
            circle(8.4f, 9.5f, 1.5f)
            moveTo(4.2f, 17.3f)
            lineTo(9.1f, 12.8f)
            lineTo(12.8f, 16f)
            lineTo(15.5f, 13.4f)
            lineTo(19.8f, 17.2f)
        }
    }
    val Pencil: ImageVector by lazy {
        stroke("Pencil") {
            moveTo(4f, 20f); lineTo(4.8f, 15.8f); lineTo(15.8f, 4.8f)
            curveTo(16.5f, 4.1f, 17.6f, 4.1f, 18.3f, 4.8f)
            lineTo(19.2f, 5.7f)
            curveTo(19.9f, 6.4f, 19.9f, 7.5f, 19.2f, 8.2f)
            lineTo(8.2f, 19.2f); close()
            line(14f, 6.6f, 17.4f, 10f)
        }
    }
    val Trash: ImageVector by lazy {
        stroke("Trash") {
            line(4.5f, 7f, 19.5f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4.6f); lineTo(15f, 4.6f); lineTo(15f, 7f)
            moveTo(6.6f, 7.2f); lineTo(7.6f, 19.8f); lineTo(16.4f, 19.8f); lineTo(17.4f, 7.2f)
            line(10.2f, 11f, 10.2f, 16f); line(13.8f, 11f, 13.8f, 16f)
        }
    }
    val Export: ImageVector by lazy {
        stroke("Export") {
            line(12f, 15f, 12f, 3.8f)
            moveTo(7.6f, 8.2f); lineTo(12f, 3.8f); lineTo(16.4f, 8.2f)
            moveTo(5f, 16.8f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 16.8f)
        }
    }
    val Import: ImageVector by lazy {
        stroke("Import") {
            line(12f, 3.8f, 12f, 15f)
            moveTo(7.6f, 10.6f); lineTo(12f, 15f); lineTo(16.4f, 10.6f)
            moveTo(5f, 16.8f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 16.8f)
        }
    }
    val Share: ImageVector by lazy {
        stroke("Share") {
            circle(18f, 5.2f, 2.3f); circle(6f, 12f, 2.3f); circle(18f, 18.8f, 2.3f)
            line(8.1f, 10.9f, 15.9f, 6.3f)
            line(8.1f, 13.1f, 15.9f, 17.7f)
        }
    }
    val Shield: ImageVector by lazy {
        stroke("Shield") {
            moveTo(12f, 3.2f); lineTo(19f, 6f); lineTo(19f, 11.6f)
            curveTo(19f, 16.1f, 16.2f, 19.3f, 12f, 20.8f)
            curveTo(7.8f, 19.3f, 5f, 16.1f, 5f, 11.6f)
            lineTo(5f, 6f); close()
            moveTo(8.5f, 11.9f); lineTo(11.2f, 14.6f); lineTo(15.8f, 9.6f)
        }
    }
    val Info: ImageVector by lazy {
        stroke("Info") {
            circle(12f, 12f, 8.5f)
            line(12f, 11f, 12f, 16.5f)
            circle(12f, 7.8f, 0.9f)
        }
    }
    val Sun: ImageVector by lazy {
        stroke("Sun") {
            circle(12f, 12f, 4f)
            ray(12f, 2.7f, 12f, 4.6f); ray(12f, 19.4f, 12f, 21.3f)
            ray(2.7f, 12f, 4.6f, 12f); ray(19.4f, 12f, 21.3f, 12f)
            ray(5.4f, 5.4f, 6.8f, 6.8f); ray(17.2f, 17.2f, 18.6f, 18.6f)
            ray(18.6f, 5.4f, 17.2f, 6.8f); ray(6.8f, 17.2f, 5.4f, 18.6f)
        }
    }
    val Moon: ImageVector by lazy {
        stroke("Moon") {
            moveTo(20f, 14.6f)
            curveTo(18.8f, 15.2f, 17.5f, 15.5f, 16f, 15.5f)
            curveTo(11.4f, 15.5f, 7.8f, 11.9f, 7.8f, 7.3f)
            curveTo(7.8f, 5.8f, 8.2f, 4.3f, 8.8f, 3f)
            curveTo(5.2f, 4f, 2.5f, 7.2f, 2.5f, 11f)
            curveTo(2.5f, 15.6f, 6.2f, 19.4f, 10.8f, 19.4f)
            curveTo(14.8f, 19.4f, 18.2f, 17.6f, 20f, 14.6f)
            close()
        }
    }
    val Phone: ImageVector by lazy {
        stroke("Phone") {
            roundRect(6.8f, 2.8f, 17.2f, 21.2f, 2.5f)
            line(10.4f, 18.2f, 13.6f, 18.2f)
        }
    }
    val Refresh: ImageVector by lazy {
        stroke("Refresh") {
            moveTo(19.5f, 9.2f)
            curveTo(18.3f, 5.8f, 15.2f, 3.8f, 11.6f, 3.8f)
            curveTo(6.9f, 3.8f, 3.2f, 7.3f, 3.2f, 11.8f)
            curveTo(3.2f, 16.5f, 7f, 20.2f, 11.8f, 20.2f)
            curveTo(15.4f, 20.2f, 18.5f, 18.2f, 19.9f, 15.1f)
            moveTo(19.8f, 4.6f); lineTo(19.5f, 9.4f); lineTo(14.8f, 9.1f)
        }
    }
    val Calendar: ImageVector by lazy {
        stroke("Calendar") {
            roundRect(3.8f, 5.4f, 20.2f, 20.2f, 3.2f)
            line(8f, 3.2f, 8f, 7.2f); line(16f, 3.2f, 16f, 7.2f)
            line(3.8f, 10.4f, 20.2f, 10.4f)
            circle(8.3f, 14.4f, 0.9f); circle(12f, 14.4f, 0.9f); circle(15.7f, 14.4f, 0.9f)
        }
    }
    val Shuffle: ImageVector by lazy {
        stroke("Shuffle") {
            moveTo(3.5f, 7f); lineTo(6.6f, 7f)
            curveTo(8.5f, 7f, 9.5f, 7.7f, 10.5f, 9f)
            lineTo(13.5f, 15f)
            curveTo(14.5f, 16.3f, 15.5f, 17f, 17.4f, 17f)
            lineTo(20.2f, 17f)
            moveTo(3.5f, 17f); lineTo(6.6f, 17f)
            curveTo(8.5f, 17f, 9.5f, 16.3f, 10.5f, 15f)
            lineTo(13.5f, 9f)
            curveTo(14.5f, 7.7f, 15.5f, 7f, 17.4f, 7f)
            lineTo(20.2f, 7f)
            moveTo(17.4f, 4.2f); lineTo(20.2f, 7f); lineTo(17.4f, 9.8f)
            moveTo(17.4f, 14.2f); lineTo(20.2f, 17f); lineTo(17.4f, 19.8f)
        }
    }
    val Rewind: ImageVector by lazy {
        stroke("Rewind") {
            moveTo(11.2f, 6.4f); lineTo(4.6f, 12f); lineTo(11.2f, 17.6f); close()
            moveTo(19.4f, 6.4f); lineTo(12.8f, 12f); lineTo(19.4f, 17.6f); close()
        }
    }
    val Stack: ImageVector by lazy {
        stroke("Stack") {
            moveTo(4f, 8.2f); lineTo(12f, 4.2f); lineTo(20f, 8.2f); lineTo(12f, 12.2f); close()
            moveTo(4f, 12.4f); lineTo(12f, 16.4f); lineTo(20f, 12.4f)
            moveTo(4f, 16.4f); lineTo(12f, 20.4f); lineTo(20f, 16.4f)
        }
    }
    val Grid: ImageVector by lazy {
        stroke("Grid") {
            roundRect(4f, 4f, 10.4f, 10.4f, 2f)
            roundRect(13.6f, 4f, 20f, 10.4f, 2f)
            roundRect(4f, 13.6f, 10.4f, 20f, 2f)
            roundRect(13.6f, 13.6f, 20f, 20f, 2f)
        }
    }
    val TextQuote: ImageVector by lazy {
        stroke("Quote") {
            curveStart(5.2f, 11.6f)
            curveTo(5.2f, 7.7f, 7.2f, 5.3f, 10.3f, 4.6f)
            moveTo(5.2f, 11.6f); lineTo(10.2f, 11.6f); lineTo(10.2f, 18.2f); lineTo(5.2f, 18.2f); close()
            moveTo(13.8f, 11.6f)
            curveTo(13.8f, 7.7f, 15.8f, 5.3f, 18.9f, 4.6f)
            moveTo(13.8f, 11.6f); lineTo(18.8f, 11.6f); lineTo(18.8f, 18.2f); lineTo(13.8f, 18.2f); close()
        }
    }
    val Bookmark: ImageVector by lazy {
        stroke("Bookmark") {
            moveTo(6.4f, 3.8f); lineTo(17.6f, 3.8f); lineTo(17.6f, 20.2f)
            lineTo(12f, 16.2f); lineTo(6.4f, 20.2f); close()
        }
    }
    val ArrowUpRight: ImageVector by lazy {
        stroke("ArrowUpRight") {
            line(7f, 17f, 17f, 7f)
            moveTo(8.4f, 7f); lineTo(17f, 7f); lineTo(17f, 15.6f)
        }
    }
    val Folder: ImageVector by lazy {
        stroke("Folder") {
            moveTo(3.6f, 7.2f); lineTo(9.3f, 7.2f); lineTo(11.2f, 9.5f); lineTo(20.4f, 9.5f)
            lineTo(20.4f, 18.8f); lineTo(3.6f, 18.8f); close()
        }
    }
}

private const val KAPPA = 0.5522848f

private fun stroke(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()

private fun PathBuilder.line(x1: Float, y1: Float, x2: Float, y2: Float) {
    moveTo(x1, y1); lineTo(x2, y2)
}

private fun PathBuilder.ray(x1: Float, y1: Float, x2: Float, y2: Float) = line(x1, y1, x2, y2)

private fun PathBuilder.curveStart(x: Float, y: Float) {
    moveTo(x, y)
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx + r, cy)
    curveTo(cx + r, cy + r * KAPPA, cx + r * KAPPA, cy + r, cx, cy + r)
    curveTo(cx - r * KAPPA, cy + r, cx - r, cy + r * KAPPA, cx - r, cy)
    curveTo(cx - r, cy - r * KAPPA, cx - r * KAPPA, cy - r, cx, cy - r)
    curveTo(cx + r * KAPPA, cy - r, cx + r, cy - r * KAPPA, cx + r, cy)
    close()
}

private fun PathBuilder.roundRect(left: Float, top: Float, right: Float, bottom: Float, radius: Float) {
    val r = radius
    moveTo(left + r, top)
    lineTo(right - r, top)
    curveTo(right - r + r * KAPPA, top, right, top + r - r * KAPPA, right, top + r)
    lineTo(right, bottom - r)
    curveTo(right, bottom - r + r * KAPPA, right - r + r * KAPPA, bottom, right - r, bottom)
    lineTo(left + r, bottom)
    curveTo(left + r - r * KAPPA, bottom, left, bottom - r + r * KAPPA, left, bottom - r)
    lineTo(left, top + r)
    curveTo(left, top + r - r * KAPPA, left + r - r * KAPPA, top, left + r, top)
    close()
}
