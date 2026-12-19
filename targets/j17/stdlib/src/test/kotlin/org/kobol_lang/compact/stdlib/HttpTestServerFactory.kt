package org.kobol_lang.compact.stdlib

import io.javalin.Javalin
import io.javalin.http.Context
import io.javalin.http.Handler

/** Javalin 7 test-server adapter for the shared KobolHttp integration tests. */
object HttpTestServerFactory {
    fun start(vararg routes: HttpTestRoute): HttpTestServer {
        val app = Javalin.create { config ->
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
                    "GET"    -> config.routes.get(route.path, handler)
                    "POST"   -> config.routes.post(route.path, handler)
                    "PUT"    -> config.routes.put(route.path, handler)
                    "DELETE" -> config.routes.delete(route.path, handler)
                    "PATCH"  -> config.routes.patch(route.path, handler)
                    else     -> throw IllegalArgumentException("Unsupported test method: ${route.method}")
                }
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
