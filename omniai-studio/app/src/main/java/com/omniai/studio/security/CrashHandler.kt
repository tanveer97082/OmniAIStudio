package com.omniai.studio.security

import android.content.Context
import android.os.Build
import com.omniai.studio.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Uncaught exception diagnostic logger that persists crash stack traces to `filesDir/crash_log.txt`
 * so users can inspect or copy crash diagnostics directly from Settings -> Storage & Crash Diagnostics.
 *
 * Stack traces are sanitized before being written: Android filesystem paths are collapsed and
 * credential-looking tokens are redacted, because the log file is surfaced in the app UI.
 */
class CrashHandler private constructor(
    private val appContext: Context,
    private val previousHandler: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            recordCrash(appContext, thread.name, throwable)
        } catch (_: Throwable) {
            // Never throw recursively from an uncaught exception handler
        } finally {
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val CRASH_LOG_FILE = "crash_log.txt"
        private const val MAX_LOG_BYTES = 100 * 1024 // 100 KB rolling cap
        private const val MAX_LINE_CHARS = 500

        // Absolute Android filesystem paths (may contain user/project names).
        private val FILESYSTEM_PATH = Regex("""/(?:data|storage|sdcard|system|proc|vendor|mnt|odm|product|apex)/[^\s:()"']+""")

        // Credential-looking fragments, replaced with a fixed sentinel.
        private val SECRET_PATTERNS: List<Pair<Regex, String>> = listOf(
            Regex("""(?i)\b(bearer)\s+[A-Za-z0-9._\-]+""") to "${'$'}1 [REDACTED]",
            Regex("""\bsk-[A-Za-z0-9_\-]{16,}""") to "[REDACTED]",
            Regex("""\bAIza[0-9A-Za-z\-_]{20,}""") to "[REDACTED]",
            Regex("""\bgh[pous]_[A-Za-z0-9]{20,}""") to "[REDACTED]",
            Regex("""\bgithub_pat_[A-Za-z0-9_]{20,}""") to "[REDACTED]",
            Regex("""\bhf_[A-Za-z0-9]{20,}""") to "[REDACTED]",
            Regex("""\bgsk_[A-Za-z0-9]{20,}""") to "[REDACTED]",
            Regex("""(?i)\b(api[_\-]?key|access_token|refresh_token|token|secret|password|passwd|authorization)\s*[:=]\s*["']?[^\s"',}]+""") to "${'$'}1=[REDACTED]"
        )

        fun install(context: Context) {
            val appCtx = context.applicationContext
            val current = Thread.getDefaultUncaughtExceptionHandler()
            if (current is CrashHandler) return
            Thread.setDefaultUncaughtExceptionHandler(CrashHandler(appCtx, current))
        }

        fun getCrashLogFile(context: Context): File = File(context.filesDir, CRASH_LOG_FILE)

        /** Collapses filesystem paths, redacts secrets and caps line length. */
        fun sanitizeCrashText(raw: String): String {
            return raw.lineSequence().joinToString("\n") { line ->
                var out = FILESYSTEM_PATH.replace(line, "<path>")
                SECRET_PATTERNS.forEach { (regex, replacement) ->
                    out = regex.replace(out, replacement)
                }
                if (out.length > MAX_LINE_CHARS) out.take(MAX_LINE_CHARS) + "…" else out
            }
        }

        fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
            val file = getCrashLogFile(context)
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))

            val exceptionLine = sanitizeCrashText(
                "${throwable::class.java.name}: ${throwable.message.orEmpty()}"
            )

            val entry = buildString {
                appendLine("====================================================")
                appendLine("Timestamp : $timestamp")
                appendLine("App Build : v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                appendLine("Device    : ${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})")
                appendLine("Thread    : $threadName")
                appendLine("Exception : $exceptionLine")
                appendLine("----------------------------------------------------")
                appendLine(sanitizeCrashText(sw.toString().trimEnd()))
                appendLine()
            }

            val existing = if (file.exists()) file.readText(Charsets.UTF_8) else ""
            val combined = entry + existing
            val trimmed = if (combined.toByteArray(Charsets.UTF_8).size > MAX_LOG_BYTES) {
                // Keep the newest entries; cut on a line boundary so entries stay readable.
                combined.take(MAX_LOG_BYTES).substringBeforeLast("\n")
            } else {
                combined
            }
            file.writeText(trimmed, Charsets.UTF_8)
        }

        fun readCrashLog(context: Context): String {
            val file = getCrashLogFile(context)
            return if (file.exists()) file.readText(Charsets.UTF_8) else ""
        }

        fun clearCrashLog(context: Context) {
            val file = getCrashLogFile(context)
            if (file.exists()) {
                file.delete()
            }
        }
    }
}
