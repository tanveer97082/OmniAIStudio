package com.omniai.studio.security

import okhttp3.CertificatePinner
import okhttp3.OkHttpClient

/**
 * Opt-in certificate pinning for the security-critical OkHttp clients
 * (Supabase auth/sync, GitHub Git Data API, AI streaming).
 *
 * Pinning is DISABLED by default. Leaf certificates rotate regularly, and a stale
 * hard-coded pin bricks the app, so pins are supplied at runtime instead of being
 * baked into the source. Always configure at least one BACKUP pin for the next
 * certificate in addition to the current pin.
 *
 * Each pin uses OkHttp's `sha256/<base64 SPKI>` format, for example:
 *
 * ```
 * CertificatePinning.configure(
 *     "api.github.com" to listOf("sha256/AAAA...current", "sha256/BBBB...backup")
 * )
 * ```
 */
object CertificatePinning {

    private val pinsByHost: MutableMap<String, List<String>> = linkedMapOf()

    /** Replaces the configured pins. Pass an empty list for a host to disable it. */
    @Synchronized
    fun configure(vararg entries: Pair<String, List<String>>) {
        pinsByHost.clear()
        entries.forEach { (host, pins) ->
            val cleanHost = host.trim().lowercase()
            val cleanPins = pins.map { it.trim() }.filter { it.startsWith("sha256/") }
            if (cleanHost.isNotBlank() && cleanPins.isNotEmpty()) {
                pinsByHost[cleanHost] = cleanPins
            }
        }
    }

    @Synchronized
    fun clear() {
        pinsByHost.clear()
    }

    @Synchronized
    fun isEnabled(): Boolean = pinsByHost.isNotEmpty()

    @Synchronized
    fun buildPinnerOrNull(): CertificatePinner? {
        if (pinsByHost.isEmpty()) return null
        val builder = CertificatePinner.Builder()
        pinsByHost.forEach { (host, pins) ->
            pins.forEach { pin -> builder.add(host, pin) }
        }
        return builder.build()
    }

    /** Applies pinning to [builder] when pins are configured; otherwise returns it unchanged. */
    fun applyTo(builder: OkHttpClient.Builder): OkHttpClient.Builder {
        val pinner = buildPinnerOrNull() ?: return builder
        return builder.certificatePinner(pinner)
    }
}
