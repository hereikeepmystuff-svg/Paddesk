package com.paddesk

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import rikka.shizuku.Shizuku

/** Setup and launch screen: Shizuku status, display list, and the two mode buttons. */
class MainActivity : ComponentActivity() {

    private lateinit var tracker: DisplayTracker
    private var displays by mutableStateOf<List<Display>>(emptyList())
    private var shizuku by mutableStateOf(false)

    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }
    private val binderListener = Shizuku.OnBinderReceivedListener { refresh() }

    private fun refresh() {
        shizuku = Privileged.shizukuReady()
        Privileged.bind()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permListener)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        tracker = DisplayTracker(this) { displays = it }
        tracker.start()
        refresh()

        setContent {
            MaterialTheme {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("PadDesk", style = MaterialTheme.typography.headlineMedium)
                    Text("Shizuku: " + if (shizuku) "ready" else "not ready (start Shizuku, then grant permission)")
                    Button(onClick = { Privileged.requestPermission(); refresh() }) { Text("Grant Shizuku permission") }
                    Button(onClick = {
                        startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                        )
                    }) { Text("Allow overlays") }

                    Text("Displays: " + displays.joinToString { "#${it.displayId} ${it.name}" })

                    Button(onClick = { startDesktop(Display.DEFAULT_DISPLAY) }) {
                        Text("Start desktop on this tablet")
                    }
                    val ext = displays.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }
                    Button(enabled = ext != null, onClick = { ext?.let { startDesktop(it.displayId) } }) {
                        Text(if (ext != null) "Start desktop on external display" else "No external display detected")
                    }
                }
            }
        }
    }

    private fun startDesktop(displayId: Int) {
        val opts = ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
        startActivity(
            Intent(this, DesktopActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            opts.toBundle(),
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        tracker.stop()
        Shizuku.removeRequestPermissionResultListener(permListener)
        Shizuku.removeBinderReceivedListener(binderListener)
    }
}
