package com.paddesk

import android.content.ComponentName
import android.content.IBinder
import android.content.pm.PackageManager
import android.content.ServiceConnection
import rikka.shizuku.Shizuku

/**
 * Single entry point for privileged shell commands. To add a root backend later,
 * keep this object's API and change only the implementation.
 */
object Privileged {

    @Volatile
    private var service: IPrivilegedService? = null

    val isConnected: Boolean get() = service != null

    private val args = Shizuku.UserServiceArgs(
        ComponentName("com.paddesk", PrivilegedService::class.java.name)
    ).daemon(false).processNameSuffix("svc").version(1)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            service = IPrivilegedService.Stub.asInterface(binder)
        }

        override fun onServiceDisconnected(name: ComponentName) {
            service = null
        }
    }

    /** Shizuku installed, running and authorised for this app? */
    fun shizukuReady(): Boolean =
        Shizuku.pingBinder() &&
            !Shizuku.isPreV11() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED

    fun requestPermission(requestCode: Int = 1001) {
        if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(requestCode)
        }
    }

    fun bind() {
        if (shizukuReady() && service == null) {
            Shizuku.bindUserService(args, connection)
        }
    }

    /** Blocking. Call off the main thread. Returns "" if not connected. */
    fun exec(command: String): String =
        try {
            service?.exec(command) ?: ""
        } catch (e: Exception) {
            "[error] ${e.message}"
        }
}
