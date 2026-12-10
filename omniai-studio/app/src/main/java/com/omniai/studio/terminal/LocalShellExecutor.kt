package com.omniai.studio.terminal

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * v3.0 Local sandbox shell executor.
 *
 * Runs commands via `ProcessBuilder("/system/bin/sh", "-c", ...)` with a configurable
 * timeout. Each invocation returns a `ShellResult` capturing exit code, stdout, and stderr.
 * Processes are destroyed with `destroyForcibly()` when they exceed the timeout or the
 * caller cancels, ensuring no orphaned background processes.
 */
class LocalShellExecutor(private val defaultTimeoutSeconds: Long = 30) {

    data class ShellResult(
        val exitCode: Int,
        val stdout: String,
        val stderr: String,
        val timedOut: Boolean
    )

    /**
     * Executes a shell command and waits up to [timeoutSeconds] for completion.
     * Returns the exit code, captured stdout/stderr, and whether the command timed out.
     */
    fun execute(command: String, timeoutSeconds: Long = defaultTimeoutSeconds): ShellResult {
        val process = try {
            ProcessBuilder("/system/bin/sh", "-c", command)
                .redirectErrorStream(false)
                .start()
        } catch (ex: Exception) {
            return ShellResult(-1, "", "Failed to start process: ${ex.message}", false)
        }

        val stdoutBuilder = StringBuilder()
        val stderrBuilder = StringBuilder()

        val stdoutThread = Thread {
            process.inputStream.bufferedReader().use { reader ->
                reader.forEachLine { stdoutBuilder.append(it).append('\n') }
            }
        }
        val stderrThread = Thread {
            process.errorStream.bufferedReader().use { reader ->
                reader.forEachLine { stderrBuilder.append(it).append('\n') }
            }
        }
        stdoutThread.start()
        stderrThread.start()

        val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        if (!finished) {
            // Kill first, otherwise the reader threads below block forever on the
            // still-open stdout/stderr streams of the hung process and the timeout
            // would never actually take effect.
            process.destroyForcibly()
            process.waitFor(2, TimeUnit.SECONDS)
        }
        stdoutThread.join(2_000)
        stderrThread.join(2_000)

        if (!finished) {
            return ShellResult(
                exitCode = -1,
                stdout = stdoutBuilder.toString(),
                stderr = stderrBuilder.toString() + "Command timed out after ${timeoutSeconds}s.",
                timedOut = true
            )
        }

        return ShellResult(
            exitCode = process.exitValue(),
            stdout = stdoutBuilder.toString(),
            stderr = stderrBuilder.toString(),
            timedOut = false
        )
    }

    /** Convenience: execute and return stdout only. */
    fun executeOutput(command: String, timeoutSeconds: Long = defaultTimeoutSeconds): String {
        return execute(command, timeoutSeconds).stdout
    }

    companion object {
        @JvmStatic
        fun run(command: String): String = LocalShellExecutor().executeOutput(command)
    }
}
