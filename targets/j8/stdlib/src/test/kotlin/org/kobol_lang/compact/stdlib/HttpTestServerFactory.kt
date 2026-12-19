package org.kobol_lang.compact.stdlib

import io.javalin.Javalin
import io.javalin.http.Context
import io.javalin.http.Handler

/** Javalin 4 test-server adapter for the shared KobolHttp integration tests. */
object HttpTestServerFactory {
    fun start(vararg routes: HttpTestRoute): HttpTestServer {
        val app = Javalin.create()

        for (route in routes) {
            val handler = Handler { ctx: Context ->
                val response = route.handler(
                    HttpTestRequest(
                        body = ctx.body(),
                        pathParams = ctx.pathParamMap(),
                        headers = ctx.headerMap().lowerKeys(),
                    ),
                )
                ctx.status(response.status).result(response.body)
            }
            when (route.method) {
                "GET"    -> app.get(route.path, handler)
                "POST"   -> app.post(route.path, handler)
                "PUT"    -> app.put(route.path, handler)
                "DELETE" -> app.delete(route.path, handler)
                "PATCH"  -> app.patch(route.path, handler)
                else     -> throw IllegalArgumentException("Unsupported test method: ${route.method}")
            }
        }

        app.start(0)
        return object : HttpTestServer {
            override fun port(): Int = app.port()
            override fun stop() { app.stop() }
        }
    }
}

private fun Map<String, String>.lowerKeys(): Map<String, String> =
    entries.associate { (key, value) -> key.lowercase() to value }
