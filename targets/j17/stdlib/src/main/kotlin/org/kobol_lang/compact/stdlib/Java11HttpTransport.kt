package org.kobol_lang.compact.stdlib

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse as JdkHttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

/**
 * Java 17 default transport. Uses java.net.http and sends PATCH directly.
 * The JDK 8 transport remains available through -Dkobol.http.transport=urlconnection.
 */
internal object Java11HttpTransport : HttpTransport {
    override fun send(
        method: String,
        url: String,
        headers: String?,
        body: String?,
        timeoutSecs: Long,
    ): HttpResponse {
        val timeoutMillis = timeoutMs(timeoutSecs).toLong()
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofMillis(timeoutMillis))
            .method(method, HttpRequest.BodyPublishers.ofString(body ?: "", StandardCharsets.UTF_8))

        parseHeaders(headers).forEach { (name, value) -> request.header(name, value) }

        val client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(timeoutMillis))
            .build()
        val response = client.send(request.build(), JdkHttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        return HttpResponse(response.statusCode(), response.body())
    }
}
