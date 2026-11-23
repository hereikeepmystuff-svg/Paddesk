package com.paddesk

import android.graphics.Rect

data class TaskInfo(
    val id: Int,
    val pkg: String,
    val mode: String,
    val bounds: Rect?,
)

/**
 * Window layer. Every shell command lives in [Cmd] so it can be corrected after the
 * Phase 0 spike (tools/spike.sh). HyperOS may differ from AOSP. NOT YET VERIFIED ON DEVICE.
 */
object WindowControl {

    private object Cmd {
        const val FREEFORM = 5 // WINDOWING_MODE_FREEFORM

        fun start(component: String, displayId: Int) =
            "am start -n $component --display $displayId --windowingMode $FREEFORM"

        // Verify exact syntax in Phase 0: `cmd activity help | grep task`
        fun resize(taskId: Int, r: Rect) =
            "cmd activity task resize $taskId ${r.left} ${r.top} ${r.right} ${r.bottom}"

        fun close(taskId: Int) = "cmd activity task remove $taskId"
        const val TASKS = "dumpsys activity activities"
    }

    /** component = "pkg/cls". Runs privileged; call off the main thread. */
    fun launch(component: String, displayId: Int): String =
        Privileged.exec(Cmd.start(component, displayId))

    fun resize(taskId: Int, bounds: Rect): String =
        Privileged.exec(Cmd.resize(taskId, bounds))

    fun close(taskId: Int): String =
        Privileged.exec(Cmd.close(taskId))

    /** Best-effort parse of `dumpsys activity activities`. Replace with a sturdier source if needed. */
    fun listTasks(): List<TaskInfo> {
        val text = Privileged.exec(Cmd.TASKS)
        val taskRe = Regex("""Task\{\w+ #(\d+) type=(\w+)[^}]*?A=\d+:([\w.]+)""")
        val modeRe = Regex("""mode=(\w+)""")
        val boundsRe = Regex("""bounds=\[(-?\d+),(-?\d+)]\[(-?\d+),(-?\d+)]""")
        val tasks = mutableListOf<TaskInfo>()
        val lines = text.lines()
        for ((i, line) in lines.withIndex()) {
            val m = taskRe.find(line) ?: continue
            val window = lines.subList(i, minOf(i + 8, lines.size)).joinToString("\n")
            val b = boundsRe.find(window)?.groupValues?.drop(1)?.map { it.toInt() }
            tasks += TaskInfo(
                id = m.groupValues[1].toInt(),
                pkg = m.groupValues[3],
                mode = modeRe.find(window)?.groupValues?.get(1) ?: "?",
                bounds = b?.let { Rect(it[0], it[1], it[2], it[3]) },
            )
        }
        return tasks
    }
}
