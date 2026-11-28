package dev.kobol.compact.parser

import dev.kobol.compact.lexer.SourcePosition

class ParseException(
    message: String,
    val pos: SourcePosition,
    val sourceLine: String = "",
) : Exception("${pos}: $message")

