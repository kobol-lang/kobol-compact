package org.kobol_lang.compact.codegen

import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes.INVOKESTATIC

/** Emit a cooperative cancellation check; no-op when no branch token is installed. */
internal fun MethodVisitor.emitCancellationCheck() {
    visitMethodInsn(INVOKESTATIC, KOBOL_CANCELLATION, "check", "()V", false)
}
