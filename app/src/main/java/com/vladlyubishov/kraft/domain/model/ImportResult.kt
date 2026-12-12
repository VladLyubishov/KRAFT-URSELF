package com.vladlyubishov.kraft.domain.model

enum class ImportResult {
    SUCCESS,

    /** Malformed JSON, unsupported format version, broken references or constraint conflict. */
    INVALID
}
