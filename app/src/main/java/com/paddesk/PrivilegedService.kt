package com.paddesk

import kotlin.system.exitProcess

/** Runs inside the Shizuku-started process, so commands execute with shell (ADB) privileges. */
class PrivilegedService : IPrivilegedService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String {
        val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
        val out = p.inputStream.bufferedReader().readText()
        val err = p.errorStream.bufferedReader().readText()
        p.waitFor()
        return if (err.isBlank()) out else "$out\n[stderr]\n$err"
    }
}
