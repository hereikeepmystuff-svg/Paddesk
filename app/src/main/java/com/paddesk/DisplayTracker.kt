package com.paddesk

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display

/** Tracks connected displays. External displays are any display with id != DEFAULT_DISPLAY. */
class DisplayTracker(context: Context, private val onChange: (List<Display>) -> Unit) {

    private val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = onChange(displays())
        override fun onDisplayRemoved(displayId: Int) = onChange(displays())
        override fun onDisplayChanged(displayId: Int) = onChange(displays())
    }

    fun displays(): List<Display> = dm.displays.toList()

    fun external(): List<Display> = displays().filter { it.displayId != Display.DEFAULT_DISPLAY }

    fun start() {
        dm.registerDisplayListener(listener, null)
        onChange(displays())
    }

    fun stop() = dm.unregisterDisplayListener(listener)
}
