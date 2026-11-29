package com.nuvio.app.features.player

import com.sun.jna.Native
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

internal class ScreenAwakeRefCounter(
    private val onActiveChanged: (Boolean) -> Unit,
) {
    private var activeCount: Int = 0

    @Synchronized
    fun acquire() {
        activeCount += 1
        if (activeCount == 1) {
            onActiveChanged(true)
        }
    }

    @Synchronized
    fun release() {
        if (activeCount <= 0) return
        activeCount -= 1
        if (activeCount == 0) {
            onActiveChanged(false)
        }
    }
}

internal object DesktopScreenAwake {
    private const val ES_SYSTEM_REQUIRED = 0x00000001
    private const val ES_DISPLAY_REQUIRED = 0x00000002
    private const val ES_CONTINUOUS = 0x80000000.toInt()

    private interface Kernel32Power : StdCallLibrary {
        fun SetThreadExecutionState(esFlags: Int): Int
    }

    private val isWindows: Boolean =
        System.getProperty("os.name").orEmpty().contains("win", ignoreCase = true)

    private val kernel32: Kernel32Power? by lazy {
        if (!isWindows) {
            null
        } else {
            runCatching {
                Native.load("kernel32", Kernel32Power::class.java, W32APIOptions.DEFAULT_OPTIONS)
            }.getOrNull()
        }
    }

    private val executor: ExecutorService by lazy {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "nuvio-screen-awake").apply {
                isDaemon = true
            }
        }
    }

    private val refCounter = ScreenAwakeRefCounter { keepAwake ->
        applyExecutionState(keepAwake)
    }

    fun acquire() {
        refCounter.acquire()
    }

    fun release() {
        refCounter.release()
    }

    private fun applyExecutionState(keepAwake: Boolean) {
        val api = kernel32 ?: return
        val flags = if (keepAwake) {
            ES_CONTINUOUS or ES_DISPLAY_REQUIRED or ES_SYSTEM_REQUIRED
        } else {
            ES_CONTINUOUS
        }
        runCatching {
            executor.execute {
                runCatching { api.SetThreadExecutionState(flags) }
            }
        }
    }
}
