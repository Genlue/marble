package com.shouji.notes.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** WCAG contrast ratio of this colour against pure white. */
fun Color.contrastWithWhite(): Float = 1.05f / (luminance() + 0.05f)

/**
 * Deepens a tinted fill just enough that white label text meets WCAG AA (4.5:1).
 * The hue stays the same; GlassUI glass optics, lens and bloom are untouched.
 */
fun Color.ensureWhiteTextContrast(minRatio: Float = 4.5f): Color {
    var result = this
    var steps = 0
    while (result.contrastWithWhite() < minRatio && steps < 14) {
        result = lerp(result, Color.Black, 0.065f)
        steps++
    }
    return result
}
