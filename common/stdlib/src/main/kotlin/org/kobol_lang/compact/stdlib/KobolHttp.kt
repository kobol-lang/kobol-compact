package org.kobol_lang.compact.stdlib

import org.kobol_lang.compact.runtime.KobolThreadState

/**
 * HTTP client facade for Java 8 Kobol programs.
 *
 * `jdk` is the default transport. Set `-Dkobol.http.transport=okhttp` to use
 * OkHttp 4.12.0, which sends PATCH directly and pools connections.
 *
 * Kobol syntax:
 *   CALL http.GET  USING url [HEADERS "K: V"] [TIMEOUT n] GIVING response
 *   CALL http.POST USING url [HEADERS "K: V"] [BODY payload] [TIMEOUT n] GIVING response
 */
object KobolHttp {

    private val lastStatus = ThreadLocal.withInitial { 0 }

    init {
        KobolThreadState.register(lastStatus)
    }

    @JvmStatic fun get(url: String, headers: String?, timeoutSecs: Long): String =
        send("GET", url, headers, null, timeoutSecs)

    @JvmStatic fun post(url: String, headers: String?, body: String?, timeoutSecs: Long): String =
        send("POST", url, headers, body, timeoutSecs)

    @JvmStatic fun put(url: String, headers: String?, body: String?, timeoutSecs: Long): String =
        send("PUT", url, headers, body, timeoutSecs)

    @JvmStatic fun delete(url: String, headers: String?, timeoutSecs: Long): String =
        send("DELETE", url, headers, null, timeoutSecs)

    @JvmStatic fun patch(url: String, headers: String?, body: String?, timeoutSecs: Long): String =
        send("PATCH", url, headers, body, timeoutSecs)

    /** Numeric HTTP status code of the last response on this thread. */
    @JvmStatic fun lastStatus(): Long = lastStatus.get().toLong()

    private fun send(
        method: String,
        url: String,
        headers: String?,
        body: String?,
        timeoutSecs: Long,
    ): String {
        val response = HttpTransports.current().send(method, url, headers, body, timeoutSecs)
        lastStatus.set(response.status)
        return response.body
    }
}
