package org.kobol_lang.compact.parser

import org.kobol_lang.compact.lexer.SourcePosition

class ParseException(
    message: String,
    val pos: SourcePosition,
    val sourceLine: String = "",
) : Exception("${pos}: $message")

