package org.kobol_lang.compact.stdlib

import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Default transport. JDK 8 rejects PATCH in [HttpURLConnection.setRequestMethod],
 * so PATCH goes over POST with `X-HTTP-Method-Override: PATCH`.
 */
internal object JdkHttpTransport : HttpTransport {
    override fun send(
        method: String,
        url: String,
        headers: String?,
        body: String?,
        timeoutSecs: Long,
    ): HttpResponse {
        val overridePatch = method == "PATCH"
        val wireMethod = if (overridePatch) "POST" else method
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = wireMethod
        connection.instanceFollowRedirects = true
        connection.connectTimeout = timeoutMs(timeoutSecs)
        connection.readTimeout = timeoutMs(timeoutSecs)

        parseHeaders(headers).forEach { (name, value) ->
            connection.setRequestProperty(name, value)
        }
        if (overridePatch) connection.setRequestProperty("X-HTTP-Method-Override", "PATCH")

        if (body != null || wireMethod in setOf("POST", "PUT")) {
            connection.doOutput = true
            connection.outputStream.use { stream ->
                stream.write((body ?: "").toByteArray(StandardCharsets.UTF_8))
            }
        }

        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            HttpResponse(code, stream?.use { it.readBytes().toString(StandardCharsets.UTF_8) } ?: "")
        } finally {
            connection.disconnect()
        }
    }
}
