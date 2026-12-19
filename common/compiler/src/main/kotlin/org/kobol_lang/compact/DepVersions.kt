package org.kobol_lang.compact

/**
 * Library versions emitted in the dependency manifest ([FeatureDetector]).
 *
 * These must stay in sync with [gradle/libs.versions.toml].
 * A single `grep -r "DepVersions\|libs.versions" .` surfaces all touch points.
 */
internal object DepVersions {
    const val JAVALIN  = BuildInfo.JAVALIN
    const val MONGODB  = BuildInfo.MONGODB
    const val JEDIS    = BuildInfo.JEDIS
    const val SLF4J    = BuildInfo.SLF4J
}

