package com.bareminimumstudios.rootandremedy.apothecary

/** All coordinates are scaled GUI pixels. Keep the controls and inventory interactive. */
class StationHudLayout(val width: Int, val inventoryTop: Int, private val cornerButton: Boolean) {
    var headerBottom = 4
        private set

    fun header(textWidth: Int, lines: Int): Int {
        // The batch and lid buttons occupy y 7..23 and the rightmost 78 pixels.
        val besideButton = textWidth + 16 <= width - 2 * 82
        val top = maxOf(headerBottom + 2, if (cornerButton && !besideButton) 27 else 6)
        headerBottom = top + 4 + 10 * lines
        return top + 2
    }

    fun helpLeft(panelWidth: Int, leftGauge: Boolean, rightGauge: Boolean): Int {
        val left = if (leftGauge) 78 else 4
        val right = width - (if (rightGauge) 79 else 4) - panelWidth
        return ((width - panelWidth) / 2).coerceIn(left, maxOf(left, right))
    }

    fun helpBottom(feedbackLines: Int): Int =
        inventoryTop - if (feedbackLines > 0) 13 + 10 * feedbackLines else 6

    // A short screen can put the exit hint and a two-line grade warning under the gauge.
    fun gaugeTop(centeredTop: Int, height: Int) =
        minOf(centeredTop, inventoryTop - height - 36).coerceAtLeast(4)
}
