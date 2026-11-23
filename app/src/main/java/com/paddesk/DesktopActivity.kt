package com.paddesk

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ResolveInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlin.concurrent.thread

/**
 * Desktop shell (Phase 1): wallpaper area, start menu, taskbar with running tasks.
 * Same activity serves as HOME (tablet screen) and SECONDARY_HOME (external display).
 * Apps launched from here open as freeform tasks on the display this shell is on.
 */
class DesktopActivity : ComponentActivity() {

    private val apps: List<ResolveInfo> by lazy {
        packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        ).filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    }

    private val displayId: Int get() = display?.displayId ?: 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Privileged.bind()

        setContent {
            var menuOpen by remember { mutableStateOf(false) }
            var tasks by remember { mutableStateOf<List<TaskInfo>>(emptyList()) }

            // Poll running tasks (replace with an event-driven source in Phase 2).
            LaunchedEffect(Unit) {
                while (true) {
                    thread { tasks = WindowControl.listTasks().filter { it.mode == "freeform" } }
                    kotlinx.coroutines.delay(2000)
                }
            }

            Box(Modifier.fillMaxSize().background(Color(0xFF0B1220))) {
                if (menuOpen) {
                    Box(
                        Modifier.align(Alignment.BottomStart).padding(bottom = 56.dp)
                            .width(560.dp).height(420.dp)
                            .background(Color(0xEE1B2538))
                            .padding(12.dp)
                    ) {
                        LazyVerticalGrid(GridCells.Adaptive(88.dp)) {
                            items(apps) { ri ->
                                Column(
                                    Modifier.clickable { launch(ri); menuOpen = false }.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Image(
                                        ri.loadIcon(packageManager).toBitmap(96, 96).asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text(
                                        ri.loadLabel(packageManager).toString(),
                                        color = Color.White, fontSize = 11.sp, maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Taskbar
                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp)
                        .background(Color(0xF0111827)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Start", color = Color.White,
                        modifier = Modifier.clickable { menuOpen = !menuOpen }
                            .background(Color(0xFF2563EB)).padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tasks) { t ->
                            Text(
                                t.pkg.substringAfterLast('.'), color = Color.White, fontSize = 12.sp,
                                modifier = Modifier.background(Color(0xFF1F2937))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun launch(ri: ResolveInfo) {
        val comp = ComponentName(ri.activityInfo.packageName, ri.activityInfo.name)
        if (Privileged.isConnected) {
            thread { WindowControl.launch(comp.flattenToShortString(), displayId) }
        } else {
            // Fallback without Shizuku: launch on this display; windowing mode is up to the system.
            val opts = ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
            startActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(comp).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                opts.toBundle(),
            )
        }
    }
}
