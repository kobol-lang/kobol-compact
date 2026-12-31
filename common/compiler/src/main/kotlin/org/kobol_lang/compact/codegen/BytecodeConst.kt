package org.kobol_lang.compact.codegen

import org.kobol_lang.compact.BuildInfo

// ---------------------------------------------------------------------------
// JVM / stdlib binary-name constants shared across all AsmEmitter files.
// Internal visibility: accessible within the :compiler module only.
// ---------------------------------------------------------------------------

internal const val JVM_VERSION       = BuildInfo.JVM_VERSION
internal const val BIGDECIMAL        = "java/math/BigDecimal"
internal const val ROUNDING          = "java/math/RoundingMode"
internal const val STRING            = "java/lang/String"
internal const val PRINTSTREAM       = "java/io/PrintStream"
internal const val SYSTEM            = "java/lang/System"
internal const val ARRAYLIST         = "java/util/ArrayList"
internal const val LINKEDHASHMAP     = "java/util/LinkedHashMap"
internal const val LOCALDATE         = "java/time/LocalDate"
internal const val LOCALTIME         = "java/time/LocalTime"
internal const val LOCALDATETIME     = "java/time/LocalDateTime"

// Runtime classes
internal const val KOBOL_EXCEPTION       = "org/kobol_lang/compact/runtime/KobolException\$ApplicationException"
internal const val KOBOL_VALIDATION_ERROR = "org/kobol_lang/compact/runtime/KobolValidationError"
internal const val KOBOL_CONCURRENT      = "org/kobol_lang/compact/runtime/KobolConcurrent"
internal const val KOBOL_CANCELLATION    = "org/kobol_lang/compact/runtime/KobolCancellation"
internal const val KOBOL_DECIMAL         = "org/kobol_lang/compact/runtime/KobolDecimal"
internal const val COMPLETABLE_FUTURE    = "java/util/concurrent/CompletableFuture"

// Logging
internal const val SLF4J_LOGGER  = "org/slf4j/Logger"
internal const val SLF4J_FACTORY = "org/slf4j/LoggerFactory"
internal const val LOGGER_FIELD  = "__LOGGER"

// Precision / math
internal const val MATH_CTX  = "org/kobol_lang/compact/stdlib/KobolMathContext"
internal const val MATH_OWN  = "org/kobol_lang/compact/stdlib/KobolMath"
internal const val JMATH_CTX = "java/math/MathContext"

// Stdlib module owners + auto-imported java.lang.* owners. The tables live in `semantic`
// (InteropSignatures.kt) as the single source of truth — shared with the type checker so the
// CALL-expression owner resolution can never fork from codegen's (F14). Re-exported here under
// the names the emitter already uses so existing call sites stay unchanged (P1).
internal val STDLIB_OWNERS = org.kobol_lang.compact.semantic.STDLIB_OWNERS
internal val JAVA_LANG_OWNERS = org.kobol_lang.compact.semantic.JAVA_LANG_OWNERS

// NoSQL + Cache
internal const val KOBOL_MONGO = "org/kobol_lang/compact/stdlib/KobolMongo"
internal const val KOBOL_REDIS = "org/kobol_lang/compact/stdlib/KobolRedis"
internal const val BSON_DESC   = "Lorg/bson/conversions/Bson;"
internal const val FILTERS     = "com/mongodb/client/model/Filters"

/**
 * JVM binary class name for a KobolType receiver (used by emitCall instance dispatch).
 * Returns null if the type cannot be used as an instance call receiver. Delegates to the shared
 * `semantic` table so the type checker and codegen agree on instance-receiver classes (F14).
 */
internal fun jvmClassForInstanceCall(type: org.kobol_lang.compact.semantic.KobolType): String? =
    org.kobol_lang.compact.semantic.instanceCallClassOf(type)

/** JVM types that require INVOKEINTERFACE rather than INVOKEVIRTUAL. */
internal val JVM_INTERFACE_TYPES = setOf(
    "java/util/List", "java/util/Map", "java/util/Set", "java/util/Collection",
    "java/util/Iterator", "java/lang/Comparable", "java/lang/Iterable",
    "java/lang/Runnable", "java/util/function/Function",
    "org/kobol_lang/data/AggregateStore", "org/kobol_lang/data/UnitOfWork",
    "org/kobol_lang/data/OutboxStore",
    "org/kobol_lang/messaging/MessagePublisher",
    "org/kobol_lang/messaging/MessageConsumer",
)

internal val COMPARISON_OPS = setOf(
    org.kobol_lang.compact.parser.ast.BinaryOp.EQ,  org.kobol_lang.compact.parser.ast.BinaryOp.NEQ,
    org.kobol_lang.compact.parser.ast.BinaryOp.LT,  org.kobol_lang.compact.parser.ast.BinaryOp.GT,
    org.kobol_lang.compact.parser.ast.BinaryOp.LEQ, org.kobol_lang.compact.parser.ast.BinaryOp.GEQ,
)

