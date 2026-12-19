package org.kobol_lang.compact.stdlib

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Optional HTTP backend. OkHttp 4.12.0 is the latest stable Java 8 line on Maven
 * Central. It sends PATCH directly, pools connections, and supports HTTP/2.
 * The shared client keeps one dispatcher and connection pool for all requests.
 */
internal object OkHttpTransport : HttpTransport {
    private val client = OkHttpClient()

    override fun send(
        method: String,
        url: String,
        headers: String?,
        body: String?,
        timeoutSecs: Long,
    ): HttpResponse {
        val millis = timeoutMs(timeoutSecs).toLong()
        val callClient = client.newBuilder()
            .connectTimeout(millis, TimeUnit.MILLISECONDS)
            .readTimeout(millis, TimeUnit.MILLISECONDS)
            .writeTimeout(millis, TimeUnit.MILLISECONDS)
            .callTimeout(millis, TimeUnit.MILLISECONDS)
            .build()

        val builder = Request.Builder().url(url)
        parseHeaders(headers).forEach { (name, value) -> builder.addHeader(name, value) }

        val requestBody = if (method in setOf("POST", "PUT", "PATCH")) {
            (body ?: "").toByteArray(StandardCharsets.UTF_8).toRequestBody("text/plain".toMediaType())
        } else {
            null
        }

        val request = builder.method(method, requestBody).build()
        callClient.newCall(request).execute().use { response ->
            return HttpResponse(response.code, response.body?.string().orEmpty())
        }
    }
}
