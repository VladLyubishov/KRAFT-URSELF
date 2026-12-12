package com.example.nothingtotrain.domain.model

/** Outcome of persisting a day plan. */
enum class SavePlanResult {
    SUCCESS,

    /** The workout already started/finished or has sessions; editing it would destroy history. */
    LOCKED,

    /** The plan failed basic validation (empty category/exercises, invalid numbers). */
    INVALID
}
