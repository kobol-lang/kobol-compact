package org.kobol_lang.compact.stdlib

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.function.Function
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Integration tests for the Java 8 KobolServer adapter.
 *
 * Uses HttpURLConnection instead of the Java 11 HTTP client. Concurrent requests
 * run on platform threads; Java 8 has no virtual threads.
 */
class KobolServerTest {

    @AfterEach fun stopServer() {
        KobolServer.stop()
    }

    private fun request(
        method: String,
        url: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
    ): Pair<Int, String> {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 5_000
        connection.readTimeout = 5_000
        headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
        if (body != null) {
            connection.doOutput = true
            connection.outputStream.use { stream ->
                stream.write(body.toByteArray(StandardCharsets.UTF_8))
            }
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            code to (stream?.use { it.readBytes().toString(StandardCharsets.UTF_8) } ?: "")
        } finally {
            connection.disconnect()
        }
    }

    private fun get(url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String> =
        request("GET", url, null, headers)

    private fun post(
        url: String,
        body: String,
        contentType: String = "application/json",
    ): Pair<Int, String> = request("POST", url, body, mapOf("Content-Type" to contentType))

    private fun startOnRandomPort(): Int {
        val socket = ServerSocket(0)
        val port = socket.localPort
        socket.close()
        KobolServer.start(port)
        return port
    }

    @Test fun `GET endpoint returns response`() {
        KobolServer.register("GET", "/hello", Function { _ -> "Hello, Kobol!" })
        val port = startOnRandomPort()
        val (code, body) = get("http://localhost:$port/hello")
        assertEquals(200, code)
        assertEquals("Hello, Kobol!", body)
    }

    @Test fun `POST endpoint receives request body`() {
        KobolServer.register("POST", "/echo", Function { body -> body })
        val port = startOnRandomPort()
        val (code, body) = post("http://localhost:$port/echo", """{"msg":"hi"}""")
        assertEquals(200, code)
        assertEquals("""{"msg":"hi"}""", body)
    }

    @Test fun `GET with path parameter resolves correctly`() {
        KobolServer.register("GET", "/users/{id}", Function { _ ->
            "user:${KobolServer.currentPathParam("id")}"
        })
        val port = startOnRandomPort()
        val (code, body) = get("http://localhost:$port/users/42")
        assertEquals(200, code)
        assertEquals("user:42", body)
    }

    @Test fun `multiple path params are all accessible`() {
        KobolServer.register("GET", "/orgs/{org}/repos/{repo}", Function { _ ->
            "${KobolServer.currentPathParam("org")}/${KobolServer.currentPathParam("repo")}"
        })
        val port = startOnRandomPort()
        val (code, body) = get("http://localhost:$port/orgs/kobol/repos/stdlib")
        assertEquals(200, code)
        assertEquals("kobol/stdlib", body)
    }

    @Test fun `RESPOND WITH STATUS 404 is returned`() {
        KobolServer.register("GET", "/missing", Function { _ ->
            KobolServer.respondStatus(404)
            "not found"
        })
        val port = startOnRandomPort()
        val (code, body) = get("http://localhost:$port/missing")
        assertEquals(404, code)
        assertEquals("not found", body)
    }

    @Test fun `RESPOND WITH STATUS 201 is returned`() {
        KobolServer.register("POST", "/items", Function { _ ->
            KobolServer.respondStatus(201)
            "created"
        })
        val port = startOnRandomPort()
        val (code, body) = post("http://localhost:$port/items", "{}")
        assertEquals(201, code)
        assertEquals("created", body)
    }

    @Test fun `query parameter is accessible`() {
        KobolServer.register("GET", "/search", Function { _ ->
            KobolServer.currentQueryParam("q")
        })
        val port = startOnRandomPort()
        val (code, body) = get("http://localhost:$port/search?q=kobol")
        assertEquals(200, code)
        assertEquals("kobol", body)
    }

    @Test fun `missing query parameter returns empty string`() {
        KobolServer.register("GET", "/search", Function { _ ->
            "[${KobolServer.currentQueryParam("q")}]"
        })
        val port = startOnRandomPort()
        val (code, body) = get("http://localhost:$port/search")
        assertEquals(200, code)
        assertEquals("[]", body)
    }

    @Test fun `incoming request header is accessible`() {
        KobolServer.register("GET", "/secure", Function { _ ->
            KobolServer.currentRequestHeader("X-Api-Key")
        })
        val port = startOnRandomPort()
        val (code, body) = get(
            "http://localhost:$port/secure",
            mapOf("X-Api-Key" to "secret-123"),
        )
        assertEquals(200, code)
        assertEquals("secret-123", body)
    }

    @Test fun `multiple routes coexist on same server`() {
        KobolServer.register("GET",  "/a", Function { _ -> "route-a" })
        KobolServer.register("GET",  "/b", Function { _ -> "route-b" })
        KobolServer.register("POST", "/c", Function { _ -> "route-c" })
        val port = startOnRandomPort()
        assertEquals(200 to "route-a", get("http://localhost:$port/a"))
        assertEquals(200 to "route-b", get("http://localhost:$port/b"))
        assertEquals(200 to "route-c", post("http://localhost:$port/c", ""))
    }

    @Test fun `unknown route returns 404`() {
        KobolServer.register("GET", "/known", Function { _ -> "ok" })
        val port = startOnRandomPort()
        val (code, _) = get("http://localhost:$port/unknown")
        assertEquals(404, code)
    }

    @Test fun `concurrent requests are handled correctly`() {
        KobolServer.register("GET", "/thread", Function { _ -> Thread.currentThread().name })
        val port = startOnRandomPort()
        val latch = CountDownLatch(20)
        val codes = Collections.synchronizedList(mutableListOf<Int>())
        repeat(20) {
            Thread {
                try {
                    codes.add(get("http://localhost:$port/thread").first)
                } finally {
                    latch.countDown()
                }
            }.apply { isDaemon = true }.start()
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS))
        assertEquals(20, codes.size)
        assertTrue(codes.all { it == 200 })
    }
}

