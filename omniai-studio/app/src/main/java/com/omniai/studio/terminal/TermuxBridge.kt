package com.omniai.studio.terminal

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * v3.0 Termux bridge integration.
 *
 * Sends commands to an installed Termux session through Termux's RUN_COMMAND
 * service (`com.termux/com.termux.app.RunCommandService`). Requires the
 * `com.termux.permission.RUN_COMMAND` permission and the `allow-external-apps=true`
 * setting inside Termux (Termux -> Settings -> allow-external-apps).
 */
class TermuxBridge(private val context: Context) {

    /** Whether the Termux app is installed on this device. */
    fun isTermuxInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(PKG_TERMUX, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    /** Whether the app holds the Termux RUN_COMMAND permission. */
    fun hasTermuxPermission(): Boolean {
        return context.checkSelfPermission(PERMISSION_RUN_COMMAND) ==
            PackageManager.PERMISSION_GRANTED
    }

    /**
     * Sends [command] to Termux for background execution via RunCommandService.
     * Returns false if Termux is not installed, the permission is missing, or
     * the service could not be started.
     */
    fun runCommand(command: String): Boolean {
        if (command.isBlank() || !isTermuxInstalled() || !hasTermuxPermission()) {
            return false
        }
        return try {
            val intent = Intent().apply {
                setClassName(PKG_TERMUX, TERMUX_RUN_COMMAND_SERVICE)
                action = ACTION_RUN_COMMAND
                putExtra(EXTRA_RUN_COMMAND_PATH, TERMUX_SHELL_PATH)
                putExtra(EXTRA_RUN_COMMAND_ARGUMENTS, arrayOf("-c", command))
                putExtra(EXTRA_RUN_COMMAND_WORKDIR, TERMUX_HOME_PATH)
                putExtra(EXTRA_RUN_COMMAND_BACKGROUND, true)
            }
            context.startService(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val PKG_TERMUX = "com.termux"

        /** Termux RUN_COMMAND service permission. */
        const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"

        /** Short form of the Termux RUN_COMMAND action string. */
        const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"

        /** Declares Termux package visibility for Android 11+ (<queries> element). */
        const val ALLOW_EXTERNAL_APPS = "allow-external-apps=true"

        private const val TERMUX_RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService"
        private const val TERMUX_SHELL_PATH = "/data/data/com.termux/files/usr/bin/bash"
        private const val TERMUX_HOME_PATH = "/data/data/com.termux/files/home"
        private const val EXTRA_RUN_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
        private const val EXTRA_RUN_COMMAND_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
        private const val EXTRA_RUN_COMMAND_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
        private const val EXTRA_RUN_COMMAND_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    }
}
