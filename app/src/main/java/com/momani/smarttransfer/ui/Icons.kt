package com.momani.smarttransfer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Simple line icons drawn from SVG path data (24x24 grid, 2px round strokes). Shapes follow the Feather icon set (MIT). */
object AppIcons {
    private fun icon(name: String, vararg paths: String, filled: Boolean = false): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = if (filled) SolidColor(Color.Black) else null,
                    stroke = if (filled) null else SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Remote by lazy { icon("remote", "M8 2h8a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z", "M10.5 7.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0-3 0z", "M9.5 13h5M9.5 17h5") }
    val Send by lazy { icon("send", "M22 2L11 13", "M22 2l-7 20-4-9-9-4 20-7z") }
    val Apps by lazy { icon("apps", "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z") }
    val Tune by lazy { icon("tune", "M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6") }
    val Tv by lazy { icon("tv", "M4 7h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2z", "M17 2l-5 5-5-5") }
    val Star by lazy { icon("star", "M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z") }
    val StarFilled by lazy { icon("star_filled", "M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z", filled = true) }
    val Wifi by lazy { icon("wifi", "M5 12.55a11 11 0 0 1 14.08 0", "M1.42 9a16 16 0 0 1 21.16 0", "M8.53 16.11a6 6 0 0 1 6.95 0", "M12 20h.01") }
    val Power by lazy { icon("power", "M18.36 6.64a9 9 0 1 1-12.73 0", "M12 2v10") }
    val Back by lazy { icon("back", "M19 12H5", "M12 19l-7-7 7-7") }
    val Home by lazy { icon("home", "M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M9 22V12h6v10") }
    val Menu by lazy { icon("menu", "M3 12h18M3 6h18M3 18h18") }
    val VolUp by lazy { icon("vol_up", "M11 5L6 9H2v6h4l5 4z", "M19.07 4.93a10 10 0 0 1 0 14.14", "M15.54 8.46a5 5 0 0 1 0 7.07") }
    val VolDown by lazy { icon("vol_down", "M11 5L6 9H2v6h4l5 4z", "M15.54 8.46a5 5 0 0 1 0 7.07") }
    val Mute by lazy { icon("mute", "M11 5L6 9H2v6h4l5 4z", "M23 9l-6 6M17 9l6 6") }
    val Play by lazy { icon("play", "M6 4l14 8-14 8z") }
    val Up by lazy { icon("up", "M6 15l6-6 6 6") }
    val Down by lazy { icon("down", "M6 9l6 6 6-6") }
    val Left by lazy { icon("left", "M15 18l-6-6 6-6") }
    val Right by lazy { icon("right", "M9 18l6-6-6-6") }
    val Trash by lazy { icon("trash", "M3 6h18", "M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6", "M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2", "M10 11v6M14 11v6") }
    val Download by lazy { icon("download", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", "M7 10l5 5 5-5", "M12 15V3") }
    val Camera by lazy { icon("camera", "M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z", "M12 17a4 4 0 1 0 0-8 4 4 0 0 0 0 8z") }
    val Shield by lazy { icon("shield", "M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z") }
    val Check by lazy { icon("check", "M20 6L9 17l-5-5") }
    val Close by lazy { icon("close", "M18 6L6 18M6 6l12 12") }
    val Search by lazy { icon("search", "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z", "M21 21l-4.35-4.35") }
    val Refresh by lazy { icon("refresh", "M23 4v6h-6M1 20v-6h6", "M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15") }
    val Info by lazy { icon("info", "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z", "M12 16v-4M12 8h.01") }
    val Link by lazy { icon("link", "M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71", "M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71") }
    val Zap by lazy { icon("zap", "M13 2L3 14h9l-1 8 10-12h-9l1-8z") }
    val Chevron by lazy { icon("chevron", "M9 18l6-6-6-6") }
    val Keyboard by lazy { icon("keyboard", "M4 6h16a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z", "M6 10h.01M10 10h.01M14 10h.01M18 10h.01M7 14h10") }
}
