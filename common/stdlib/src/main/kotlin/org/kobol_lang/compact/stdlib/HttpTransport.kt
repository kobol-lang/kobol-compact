package org.kobol_lang.compact.stdlib

/** Minimal HTTP result shared by all Kobol 8 transport backends. */
internal data class HttpResponse(val status: Int, val body: String)

/** Transport boundary behind [KobolHttp]. */
internal interface HttpTransport {
    fun send(
        method: String,
        url: String,
        headers: String?,
        body: String?,
        timeoutSecs: Long,
    ): HttpResponse
}
