package org.kobol_lang.compact.stdlib

import io.javalin.Javalin
import io.javalin.http.Context
import io.javalin.http.Handler
import io.javalin.http.HandlerType
import org.kobol_lang.compact.runtime.KobolThreadState
import java.util.concurrent.CountDownLatch
import java.util.function.Function

/**
 * HTTP server for Java 8 Kobol REST programs, backed by Javalin 4 (Jetty 9).
 *
 * Kobol syntax:
 *   SERVER AT PORT 8080:
 *     ENDPOINT GET "/hello":
 *       RESPOND WITH "Hello!" AS JSON
 *     ENDPOINT POST "/echo":
 *       RESPOND WITH body AS JSON
 *     ENDPOINT GET '/users/{id}':
 *       RESPOND WITH "user: {id}"
 *   END-SERVER
 *
 * Routes are registered after Javalin.create(); Javalin 4 allows route
 * registration before start(). [start] blocks until JVM shutdown via a latch.
 */
object KobolServer {

    private var app: Javalin? = null

    private data class Route(val method: String, val path: String, val handler: Function<String, String>)
    private val pending = mutableListOf<Route>()

    private val tlBody           = ThreadLocal.withInitial { "" }
    private val tlResponse       = ThreadLocal.withInitial { "" }
    private val tlStatus         = ThreadLocal.withInitial { 200 }
    private val tlPathParams     = ThreadLocal.withInitial<Map<String, String>> { emptyMap() }
    private val tlQueryParams    = ThreadLocal.withInitial<Map<String, List<String>>> { emptyMap() }
    private val tlRequestHeaders = ThreadLocal.withInitial<Map<String, String>> { emptyMap() }

    init {
        listOf(tlBody, tlResponse, tlStatus, tlPathParams, tlQueryParams, tlRequestHeaders)
            .forEach(KobolThreadState::register)
    }

    @JvmStatic fun register(method: String, path: String, handler: Function<String, String>) {
        pending.add(Route(method.uppercase(), path, handler))
    }

    @JvmStatic fun start(port: Int) {
        val routes = pending.toList()
        val javalin = Javalin.create()

        for ((method, path, handler) in routes) {
            val kobolHandler = Handler { ctx: Context ->
                tlBody.set(ctx.body())
                tlResponse.set("")
                tlStatus.set(200)
                tlPathParams.set(ctx.pathParamMap())
                tlQueryParams.set(ctx.queryParamMap())
                tlRequestHeaders.set(ctx.headerMap())
                val resp = handler.apply(ctx.body())
                ctx.status(tlStatus.get())
                ctx.result(resp)
            }
            when (method) {
                "GET"    -> javalin.get(path, kobolHandler)
                "POST"   -> javalin.post(path, kobolHandler)
                "PUT"    -> javalin.put(path, kobolHandler)
                "DELETE" -> javalin.delete(path, kobolHandler)
                "PATCH"  -> javalin.patch(path, kobolHandler)
                else     -> javalin.addHandler(HandlerType.valueOf(method), path, kobolHandler)
            }
        }

        javalin.start(port)
        app = javalin
    }

    /** Block calling thread until JVM shutdown. Call after start() in production main. */
    @JvmStatic fun awaitShutdown() {
        val latch = CountDownLatch(1)
        Runtime.getRuntime().addShutdownHook(Thread(latch::countDown, "kobol-server-shutdown"))
        try {
            latch.await()
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    @JvmStatic fun stop() {
        app?.stop()
        app = null
        pending.clear()
    }

    @JvmStatic fun respond(value: String)      { tlResponse.set(value) }
    @JvmStatic fun currentResponse(): String   = tlResponse.get()
    @JvmStatic fun currentBody(): String       = tlBody.get()
    @JvmStatic fun respondStatus(code: Int)    { tlStatus.set(code) }
    @JvmStatic fun currentPathParam(name: String): String  = tlPathParams.get()[name] ?: ""
    @JvmStatic fun currentQueryParam(name: String): String = tlQueryParams.get()[name]?.firstOrNull() ?: ""
    @JvmStatic fun currentRequestHeader(name: String): String = tlRequestHeaders.get()[name] ?: ""
}

