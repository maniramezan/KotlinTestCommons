package io.github.maniramezan.testcommons.compose

/**
 * What the screen looked like when a block run by `withFailureDiagnostics` failed.
 *
 * @property error The failure, which `withFailureDiagnostics` rethrows after reporting.
 * @property semanticsTree The unmerged semantics tree of every root, as `printToString` renders it, or a note
 *   saying why it could not be read.
 * @property screenshot The first root's pixels as PNG bytes, or `null` when no root could be captured.
 */
public class UiFailureReport(
    public val error: Throwable,
    public val semanticsTree: String,
    public val screenshot: ByteArray?,
)
