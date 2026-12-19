package org.kobol_lang.compact.stdlib

import org.kobol_lang.compact.BuildInfo
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

data class HttpTestRequest(
    val body: String,
    val pathParams: Map<String, String>,
    val headers: Map<String, String>,
)

data class HttpTestResponse(val body: String = "", val status: Int = 200)

data class HttpTestRoute(
    val method: String,
    val path: String,
    val handler: (HttpTestRequest) -> HttpTestResponse,
)

interface HttpTestServer {
    fun port(): Int
    fun stop()
}

/**
 * Integration tests for [KobolHttp].
 * Target modules supply [HttpTestServerFactory] so the same assertions run on both Javalin versions.
 */
class KobolHttpTest {

    private var mockServer: HttpTestServer? = null
    private var port = 0

    @BeforeEach fun startMockServer() {
        mockServer = HttpTestServerFactory.start(
            HttpTestRoute("GET", "/hello") { HttpTestResponse("Hello, World!") },
            HttpTestRoute("GET", "/status/{code}") { request ->
                val code = request.pathParams.getValue("code").toInt()
                HttpTestResponse("status-$code", code)
            },
            HttpTestRoute("POST", "/echo") { request -> HttpTestResponse(request.body) },
            HttpTestRoute("PUT", "/resource") { request -> HttpTestResponse("updated:${request.body}") },
            HttpTestRoute("DELETE", "/resource") { HttpTestResponse("deleted") },
            HttpTestRoute("PATCH", "/resource") { request -> HttpTestResponse("patched:${request.body}") },
            HttpTestRoute("PATCH", "/patch-method") { request ->
                HttpTestResponse(request.headers["x-http-method-override"] ?: "none")
            },
            HttpTestRoute("GET", "/header-echo") { request ->
                HttpTestResponse(request.headers["x-custom"] ?: "missing")
            },
        )
        port = mockServer!!.port()
    }

    @AfterEach fun stopMockServer() {
        mockServer?.stop()
    }

    @Test fun `GET returns response body`() {
        val result = KobolHttp.get("http://localhost:$port/hello", null, 5L)
        assertEquals("Hello, World!", result)
    }

    @Test fun `GET with header is sent to server`() {
        val result = KobolHttp.get(
            "http://localhost:$port/header-echo",
            "X-Custom: my-value",
            5L,
        )
        assertEquals("my-value", result)
    }

    @Test fun `GET with multi-line headers are all sent`() {
        val app = HttpTestServerFactory.start(
            HttpTestRoute("GET", "/multi") { request ->
                val a = request.headers["x-a"] ?: ""
                val b = request.headers["x-b"] ?: ""
                HttpTestResponse("$a-$b")
            },
        )
        try {
            val result = KobolHttp.get("http://localhost:${app.port()}/multi", "X-A: foo\nX-B: bar", 5L)
            assertEquals("foo-bar", result)
        } finally {
            app.stop()
        }
    }

    @Test fun `GET uses default timeout of 30s`() {
        val result = KobolHttp.get("http://localhost:$port/hello", null, 0L)
        assertEquals("Hello, World!", result)
    }

    @Test fun `lastStatus returns HTTP status code`() {
        KobolHttp.get("http://localhost:$port/status/404", null, 5L)
        assertEquals(404L, KobolHttp.lastStatus())
    }

    @Test fun `POST sends body and returns response`() {
        val result = KobolHttp.post("http://localhost:$port/echo", null, "hello kobol", 5L)
        assertEquals("hello kobol", result)
    }

    @Test fun `POST with null body sends empty body`() {
        val result = KobolHttp.post("http://localhost:$port/echo", null, null, 5L)
        assertEquals("", result)
    }

    @Test fun `PUT sends body`() {
        val result = KobolHttp.put("http://localhost:$port/resource", null, "payload", 5L)
        assertEquals("updated:payload", result)
    }

    @Test fun `DELETE request succeeds`() {
        val result = KobolHttp.delete("http://localhost:$port/resource", null, 5L)
        assertEquals("deleted", result)
    }

    @Test fun `PATCH sends body`() {
        val result = KobolHttp.patch("http://localhost:$port/resource", null, "delta", 5L)
        assertEquals("patched:delta", result)
    }

    @Test fun `default transport sends target PATCH marker`() {
        val result = KobolHttp.patch("http://localhost:$port/patch-method", null, "delta", 5L)
        assertEquals(BuildInfo.HTTP_PATCH_MARKER, result)
    }

    @Test fun `okhttp transport sends direct PATCH`() {
        withTransport("okhttp") {
            val result = KobolHttp.patch("http://localhost:$port/patch-method", null, "delta", 5L)
            assertEquals("none", result)
        }
    }

    @Test fun `okhttp transport preserves status and headers`() {
        withTransport("okhttp") {
            val result = KobolHttp.get(
                "http://localhost:$port/header-echo",
                "X-Custom: okhttp-value",
                5L,
            )
            assertEquals("okhttp-value", result)
            assertEquals(200L, KobolHttp.lastStatus())
        }
    }

    private fun withTransport(name: String, block: () -> Unit) {
        val previous = System.getProperty(KOBOL_HTTP_TRANSPORT_PROPERTY)
        System.setProperty(KOBOL_HTTP_TRANSPORT_PROPERTY, name)
        try {
            block()
        } finally {
            if (previous == null) System.clearProperty(KOBOL_HTTP_TRANSPORT_PROPERTY)
            else System.setProperty(KOBOL_HTTP_TRANSPORT_PROPERTY, previous)
        }
    }
}
