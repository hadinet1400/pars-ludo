package com.parsludo.app

import android.app.Application
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Stores the last uncaught exception so the next launch can show it instead of
 * silently closing. This is purely diagnostic; it never changes gameplay.
 */
class ParsLudoApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrash(this, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val FILE_NAME = "last_crash.txt"

        fun crashFile(app: Application): File = File(app.filesDir, FILE_NAME)

        fun hasPendingCrash(app: Application): Boolean =
            crashFile(app).let { it.exists() && it.length() > 0 }

        fun readCrash(app: Application): String =
            runCatching { crashFile(app).readText() }.getOrDefault("")

        fun clearCrash(app: Application) {
            runCatching { crashFile(app).delete() }
        }

        private fun writeCrash(app: Application, throwable: Throwable) {
            val writer = StringWriter()
            throwable.printStackTrace(PrintWriter(writer))
            val header = buildString {
                appendLine("Pars Ludo ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                appendLine("Device ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Thread ${Thread.currentThread().name}")
                appendLine("----")
            }
            crashFile(app).writeText(header + writer.toString())
        }
    }
}
