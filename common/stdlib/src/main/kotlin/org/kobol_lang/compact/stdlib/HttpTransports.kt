package org.kobol_lang.compact.stdlib

import org.kobol_lang.compact.BuildInfo

const val KOBOL_HTTP_TRANSPORT_PROPERTY = "kobol.http.transport"

/** Selects the HTTP backend on each call so launchers can configure it per JVM. */
internal object HttpTransports {
    fun current(): HttpTransport =
        when (System.getProperty(KOBOL_HTTP_TRANSPORT_PROPERTY, "jdk").trim().lowercase()) {
            "jdk" -> defaultTransport()
            "urlconnection" -> JdkHttpTransport
            "java11", "httpclient" -> targetTransport("org.kobol_lang.compact.stdlib.Java11HttpTransport")
            "okhttp" -> OkHttpTransport
            else -> throw IllegalArgumentException(
                "Unknown $KOBOL_HTTP_TRANSPORT_PROPERTY value: " +
                    System.getProperty(KOBOL_HTTP_TRANSPORT_PROPERTY),
            )
        }

    private fun defaultTransport(): HttpTransport =
        if (BuildInfo.DEFAULT_HTTP_TRANSPORT == "jdk") JdkHttpTransport
        else targetTransport("org.kobol_lang.compact.stdlib.Java11HttpTransport")

    private fun targetTransport(className: String): HttpTransport = runCatching {
        Class.forName(className).getField("INSTANCE").get(null) as HttpTransport
    }.getOrElse { throw IllegalStateException("HTTP transport unavailable: $className", it) }
}
