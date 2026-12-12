package com.vladlyubishov.kraft.domain.model

/**
 * Import limits shared by the file picker and the repository. A realistic backup of this
 * app is measured in kilobytes; anything near the limit is either corrupt or hostile and
 * must be rejected before it can exhaust memory.
 */
object BackupLimits {
    const val MAX_CHARS = 10_000_000
}
