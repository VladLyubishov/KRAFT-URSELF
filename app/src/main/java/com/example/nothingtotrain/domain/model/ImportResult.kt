package com.example.nothingtotrain.domain.model

enum class ImportResult {
    SUCCESS,

    /** Malformed JSON, unsupported format version, broken references or constraint conflict. */
    INVALID
}
