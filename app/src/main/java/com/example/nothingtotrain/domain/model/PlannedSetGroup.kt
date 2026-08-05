package com.example.nothingtotrain.domain.model

data class PlannedSetGroup(
    val id: Long,
    val orderIndex: Int,
    val setsCount: Int,
    val reps: Int,
    val weight: Double
)
