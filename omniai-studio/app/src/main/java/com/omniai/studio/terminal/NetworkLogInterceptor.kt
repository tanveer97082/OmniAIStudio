package com.omniai.studio.terminal

import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/**
 * v3.0 Masked OkHttp network log interceptor.
 *
 * Inspects outgoing requests and incoming responses, masking sensitive headers
 * (notably `apikey`) so secrets never appear in log output. Masked values are
 * replaced with the `***MASKED***` sentinel.
 */
object NetworkLogInterceptor : Interceptor {

    private val enabled = true

    private val MASKED = "***MASKED***"

    // Headers whose values must always be masked in logs.
    private val SENSITIVE_HEADERS = setOf(
        "apikey",
        "authorization",
        "x-api-key",
        "cookie",
        "set-cookie",
        "proxy-authorization"
    )

    // Query parameters that commonly carry credentials (e.g. Gemini ?key=...).
    private val SENSITIVE_QUERY_PARAMS = setOf(
        "apikey",
        "api_key",
        "key",
        "token",
        "access_token",
        "refresh_token",
        "secret",
        "client_secret"
    )

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (enabled) {
            logRequest(request)
        }
        val response = chain.proceed(request)
        if (enabled) {
            logResponse(response)
        }
        return response
    }

    private fun logRequest(request: Request) {
        val url = maskUrl(request.url.toString())
        val method = request.method
        val headers = maskHeaders(request.headers)
        System.out.println(
            "[OmniNetLog] REQUEST $method $url\n" +
            "Headers: $headers"
        )
    }

    private fun logResponse(response: Response) {
        val request = response.request
        val code = response.code
        val message = response.message
        val headers = maskHeaders(response.headers)
        System.out.println(
            "[OmniNetLog] RESPONSE $code $message ${request.method} ${maskUrl(request.url.toString())}\n" +
            "Headers: $headers"
        )
    }

    /** Masks credential-bearing query parameter values so URLs can be logged safely. */
    private fun maskUrl(rawUrl: String): String {
        val queryStart = rawUrl.indexOf('?')
        if (queryStart < 0) return rawUrl
        val base = rawUrl.substring(0, queryStart)
        val maskedQuery = rawUrl.substring(queryStart + 1)
            .split('&')
            .joinToString("&") { pair ->
                val eq = pair.indexOf('=')
                if (eq <= 0) {
                    pair
                } else {
                    val name = pair.substring(0, eq)
                    if (name.lowercase() in SENSITIVE_QUERY_PARAMS) {
                        "$name=$MASKED"
                    } else {
                        pair
                    }
                }
            }
        return "$base?$maskedQuery"
    }

    private fun maskHeaders(headers: Headers): String {
        return headers.toMultimap().entries.joinToString("; ") { (name, values) ->
            val maskedValue = if (name.lowercase() in SENSITIVE_HEADERS) {
                MASKED
            } else {
                values.joinToString(",")
            }
            "$name=$maskedValue"
        }
    }

    fun maskSecret(value: String): String = MASKED
}
