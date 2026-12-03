package com.goflowstudio.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Go-Flow's own minimal line icons, drawn for this app on a 24-unit grid with round caps and
 * joins. Tint them with `Icon(tint = …)`.
 */
object GoFlowIcons {
    // Navigation
    val Home: ImageVector by lazy { line("Home", "M3.5 10.6 12 3.8l8.5 6.8", "M5.5 9v10a1.5 1.5 0 0 0 1.5 1.5h10a1.5 1.5 0 0 0 1.5-1.5V9", "M10 20.5v-4.5a2 2 0 0 1 4 0v4.5") }
    val Studio: ImageVector by lazy { line("Studio", "M3.5 9.5h17v9a1.5 1.5 0 0 1-1.5 1.5H5a1.5 1.5 0 0 1-1.5-1.5z", "M3.5 9.5V6.5A1.5 1.5 0 0 1 5 5h14a1.5 1.5 0 0 1 1.5 1.5v3", "M8.6 5l-2 4.5", "M13.6 5l-2 4.5", "M18.6 5l-2 4.5") }
    val Browser: ImageVector by lazy { line("Browser", CIRCLE_85, "M3.5 12h17", "M12 3.5c-2.3 2.3-3.5 5.2-3.5 8.5s1.2 6.2 3.5 8.5", "M12 3.5c2.3 2.3 3.5 5.2 3.5 8.5s-1.2 6.2-3.5 8.5") }
    val Library: ImageVector by lazy { line("Library", "M12 3.5 20.5 8 12 12.5 3.5 8z", "M3.5 12 12 16.5 20.5 12", "M3.5 16 12 20.5 20.5 16") }
    val Settings: ImageVector by lazy { line("Settings", "M4 7.5h7", "M15 7.5h5", "M13 5.5a2 2 0 1 0 0 4a2 2 0 1 0 0-4z", "M4 16.5h3", "M11 16.5h9", "M9 14.5a2 2 0 1 0 0 4a2 2 0 1 0 0-4z") }

    // Actions
    val Bell: ImageVector by lazy { line("Bell", "M18 16.5V11a6 6 0 1 0-12 0v5.5l-1.5 2h15z", "M10 20.5a2 2 0 0 0 4 0") }
    val User: ImageVector by lazy { line("User", "M12 4.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7z", "M5 20c.9-3.5 3.6-5.5 7-5.5s6.1 2 7 5.5") }
    val Plus: ImageVector by lazy { line("Plus", "M12 5v14", "M5 12h14") }
    val Sparkle: ImageVector by lazy { line("Sparkle", SPARKLE_MAIN, SPARKLE_SMALL) }
    val SparkleFilled: ImageVector by lazy { filled("SparkleFilled", SPARKLE_MAIN, SPARKLE_SMALL) }
    val ArrowRight: ImageVector by lazy { line("ArrowRight", "M5 12h14", "M13.5 6.5 19 12l-5.5 5.5") }
    val ArrowLeft: ImageVector by lazy { line("ArrowLeft", "M19 12H5", "M10.5 6.5 5 12l5.5 5.5") }
    val ChevronRight: ImageVector by lazy { line("ChevronRight", "M9.5 6l6 6-6 6") }
    val ChevronLeft: ImageVector by lazy { line("ChevronLeft", "M14.5 6l-6 6 6 6") }
    val ChevronDown: ImageVector by lazy { line("ChevronDown", "M6 9.5l6 6 6-6") }
    val Close: ImageVector by lazy { line("Close", "M6.5 6.5l11 11", "M17.5 6.5l-11 11") }
    val Check: ImageVector by lazy { line("Check", "M5 12.5l4.5 4.5L19 7.5") }
    val Refresh: ImageVector by lazy { line("Refresh", "M19.8 12a7.8 7.8 0 1 1-2.28-5.52", "M17.52 2.9v3.58h-3.58") }
    val Search: ImageVector by lazy { line("Search", "M11 4.5a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13z", "M16 16l4.5 4.5") }
    val ExternalLink: ImageVector by lazy { line("ExternalLink", "M14 4.5h5.5V10", "M19.5 4.5 11 13", "M17 13.5v5a1.5 1.5 0 0 1-1.5 1.5h-10A1.5 1.5 0 0 1 4 18.5v-10A1.5 1.5 0 0 1 5.5 7h5") }
    val Trash: ImageVector by lazy { line("Trash", "M4.5 7h15", "M9.5 7V5.5A1.5 1.5 0 0 1 11 4h2a1.5 1.5 0 0 1 1.5 1.5V7", "M6.5 7l.8 11.6A1.5 1.5 0 0 0 8.8 20h6.4a1.5 1.5 0 0 0 1.5-1.4L17.5 7", "M10.5 11v5", "M13.5 11v5") }
    val Pencil: ImageVector by lazy { line("Pencil", "M4.5 19.5l.9-4.1L15.6 5.2a2 2 0 0 1 2.8 0l.4.4a2 2 0 0 1 0 2.8L8.6 18.6z", "M13.5 7.3l3.2 3.2") }
    val Copy: ImageVector by lazy { line("Copy", "M9 8.5h9a1.5 1.5 0 0 1 1.5 1.5v9a1.5 1.5 0 0 1-1.5 1.5H9A1.5 1.5 0 0 1 7.5 19v-9A1.5 1.5 0 0 1 9 8.5z", "M16.5 5.5V5A1.5 1.5 0 0 0 15 3.5H6A1.5 1.5 0 0 0 4.5 5v9A1.5 1.5 0 0 0 6 15.5h.5") }
    val Desktop: ImageVector by lazy { line("Desktop", "M5 4.5h14a1.5 1.5 0 0 1 1.5 1.5v8.5A1.5 1.5 0 0 1 19 16H5a1.5 1.5 0 0 1-1.5-1.5V6A1.5 1.5 0 0 1 5 4.5z", "M9 20h6", "M12 16v4") }
    val Download: ImageVector by lazy { line("Download", "M12 4v11", "M7 10.5l5 5 5-5", "M5 19.5h14") }
    val More: ImageVector by lazy { line("More", "M6 12h.01", "M12 12h.01", "M18 12h.01", stroke = 2.6f) }

    // Media
    val Play: ImageVector by lazy { line("Play", PLAY) }
    val PlayFilled: ImageVector by lazy { filled("PlayFilled", PLAY) }
    val Image: ImageVector by lazy { line("Image", "M5 4.5h14a1.5 1.5 0 0 1 1.5 1.5v12a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 18V6A1.5 1.5 0 0 1 5 4.5z", "M9 8a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z", "M20.5 15l-4.5-4.5-9 9") }
    val Video: ImageVector by lazy { line("Video", "M5 6.5h8.5a1.5 1.5 0 0 1 1.5 1.5v8a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 16V8A1.5 1.5 0 0 1 5 6.5z", "M15 10.5l5.5-3v9l-5.5-3") }
    val Film: ImageVector by lazy { line("Film", "M5 4h14a1.5 1.5 0 0 1 1.5 1.5v13A1.5 1.5 0 0 1 19 20H5a1.5 1.5 0 0 1-1.5-1.5v-13A1.5 1.5 0 0 1 5 4z", "M8 4v16", "M16 4v16", "M3.5 9H8", "M3.5 15H8", "M16 9h4.5", "M16 15h4.5") }
    val Mic: ImageVector by lazy { line("Mic", "M9 6.5a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0z", "M5.5 11.5a6.5 6.5 0 0 0 13 0", "M12 18v2.5") }
    val Waveform: ImageVector by lazy { line("Waveform", "M4 10v4", "M8 6.5v11", "M12 3.5v17", "M16 6.5v11", "M20 10v4") }
    val Music: ImageVector by lazy { line("Music", "M9 18V5.5l11-2V16", "M6.5 15.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z", "M17.5 13.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z") }
    val Layers: ImageVector get() = Library
    val Timer: ImageVector by lazy { line("Timer", "M12 5.5a7.5 7.5 0 1 0 0 15a7.5 7.5 0 1 0 0-15z", "M12 9.5V13l2.5 1.5", "M9.5 3h5") }

    // Production system
    val Wand: ImageVector by lazy { line("Wand", "M4.5 19.5 15 9", "M13.2 7.6l3.2 3.2", "M18 3.5v3", "M16.5 5h3", "M20.5 10.5v2", "M19.5 11.5h2", "M10.5 3.5v2", "M9.5 4.5h2") }
    val Puzzle: ImageVector by lazy { line("Puzzle", "M9 4.5h2.2a1.8 1.8 0 1 1 3.6 0H17a1.5 1.5 0 0 1 1.5 1.5v2.7a1.8 1.8 0 1 1 0 3.6V17a1.5 1.5 0 0 1-1.5 1.5h-2.7a1.8 1.8 0 1 0-3.6 0H8A1.5 1.5 0 0 1 6.5 17v-3.2a1.8 1.8 0 1 0 0-3.6V6A1.5 1.5 0 0 1 8 4.5z") }
    val Scissors: ImageVector by lazy { line("Scissors", "M6.5 4.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z", "M6.5 14.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5z", "M8.6 8.4 19.5 17", "M8.6 15.6 19.5 7") }
    val Cloud: ImageVector by lazy { line("Cloud", CLOUD) }
    val CloudOff: ImageVector by lazy { line("CloudOff", CLOUD, "M3.5 3.5l17 17") }
    val Package: ImageVector by lazy { line("Package", "M12 3.5l8 4.5v8l-8 4.5-8-4.5v-8z", "M4 8l8 4.5L20 8", "M12 12.5v8") }
    val Activity: ImageVector by lazy { line("Activity", "M3.5 12h3.8l2.4-6 4.6 12 2.4-6h3.8") }

    // Status and information
    val Shield: ImageVector by lazy { line("Shield", "M12 3.5l7 2.8v5.4c0 4.3-2.9 7.5-7 8.8-4.1-1.3-7-4.5-7-8.8V6.3z", "M9 12l2.2 2.2L15.5 10") }
    val Info: ImageVector by lazy { line("Info", CIRCLE_85, "M12 11v5.5", "M12 7.9v.01") }
    val Alert: ImageVector by lazy { line("Alert", "M10.3 4.9 2.9 17.7A2 2 0 0 0 4.6 20.7h14.8a2 2 0 0 0 1.7-3L13.7 4.9a2 2 0 0 0-3.4 0z", "M12 9.5v4.5", "M12 17.2v.01") }
    val CheckCircle: ImageVector by lazy { line("CheckCircle", CIRCLE_85, "M8.5 12.2l2.4 2.4 4.6-4.8") }
    val Lock: ImageVector by lazy { line("Lock", "M7 10.5h10a1.5 1.5 0 0 1 1.5 1.5v6.5A1.5 1.5 0 0 1 17 20H7a1.5 1.5 0 0 1-1.5-1.5V12A1.5 1.5 0 0 1 7 10.5z", "M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5") }

    // Content and settings
    val Folder: ImageVector by lazy { line("Folder", "M3.5 7A1.5 1.5 0 0 1 5 5.5h4.3l2 2.2H19a1.5 1.5 0 0 1 1.5 1.5v8.3A1.5 1.5 0 0 1 19 19H5a1.5 1.5 0 0 1-1.5-1.5z") }
    val Document: ImageVector by lazy { line("Document", "M14 3.5H7.5A1.5 1.5 0 0 0 6 5v14a1.5 1.5 0 0 0 1.5 1.5h9A1.5 1.5 0 0 0 18 19V7.5z", "M14 3.5v4h4", "M9 12h6", "M9 15.5h4") }
    val Grid: ImageVector by lazy { line("Grid", square(4f, 4f), square(14f, 4f), square(4f, 14f), square(14f, 14f)) }
    val Bulb: ImageVector by lazy { line("Bulb", "M9.5 17.5h5", "M10.5 20.5h3", "M12 3.5a5.5 5.5 0 0 0-3.2 10c.7.5 1 1.2 1 2V16h4.4v-.5c0-.8.3-1.5 1-2A5.5 5.5 0 0 0 12 3.5z") }
    val Database: ImageVector by lazy { line("Database", "M5 6.5c0-1.7 3.1-3 7-3s7 1.3 7 3-3.1 3-7 3-7-1.3-7-3z", "M5 6.5v11c0 1.7 3.1 3 7 3s7-1.3 7-3v-11", "M5 12c0 1.7 3.1 3 7 3s7-1.3 7-3") }
    val Droplet: ImageVector by lazy { line("Droplet", "M12 3.5c3.3 3.7 5.5 7 5.5 10.2a5.5 5.5 0 0 1-11 0C6.5 10.5 8.7 7.2 12 3.5z") }
    val Wind: ImageVector by lazy { line("Wind", "M4 9h9.5a2.5 2.5 0 1 0-2.5-2.5", "M4 12.5h13.5a2.5 2.5 0 1 1-2.5 2.5", "M4 16h5") }
    val Phone: ImageVector by lazy { line("Phone", "M8 3.5h8a1.5 1.5 0 0 1 1.5 1.5v14a1.5 1.5 0 0 1-1.5 1.5H8A1.5 1.5 0 0 1 6.5 19V5A1.5 1.5 0 0 1 8 3.5z", "M11 17.5h2") }
}

private const val CIRCLE_85 = "M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17z"
private const val SPARKLE_MAIN = "M12 3.5c.6 4.2 2.3 5.9 6.5 6.5-4.2.6-5.9 2.3-6.5 6.5-.6-4.2-2.3-5.9-6.5-6.5 4.2-.6 5.9-2.3 6.5-6.5z"
private const val SPARKLE_SMALL = "M18.5 15.5c.25 1.6.9 2.25 2.5 2.5-1.6.25-2.25.9-2.5 2.5-.25-1.6-.9-2.25-2.5-2.5 1.6-.25 2.25-.9 2.5-2.5z"
private const val PLAY = "M8 6.2v11.6a1 1 0 0 0 1.5.86l9.3-5.8a1 1 0 0 0 0-1.72L9.5 5.34A1 1 0 0 0 8 6.2z"
private const val CLOUD = "M7.5 18.5a4.5 4.5 0 0 1-.4-8.98A5.5 5.5 0 0 1 17.6 9a4.75 4.75 0 0 1-.6 9.5z"

private fun square(x: Float, y: Float): String =
    "M${x + 1} ${y}h4a1 1 0 0 1 1 1v4a1 1 0 0 1-1 1h-4a1 1 0 0 1-1-1v-4a1 1 0 0 1 1-1z"

private fun line(name: String, vararg paths: String, stroke: Float = 1.6f): ImageVector =
    build(name, paths, filled = false, stroke = stroke)

private fun filled(name: String, vararg paths: String): ImageVector =
    build(name, paths, filled = true, stroke = 0f)

private fun build(name: String, paths: Array<out String>, filled: Boolean, stroke: Float): ImageVector {
    val builder = ImageVector.Builder(
        name = "GoFlow.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    for (path in paths) {
        builder.addPath(
            pathData = addPathNodes(path),
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = if (filled) null else SolidColor(Color.Black),
            strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}
