package com.example.nothingtotrain.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "planned_set_groups",
    foreignKeys = [
        ForeignKey(
            entity = PlannedExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["plannedExerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plannedExerciseId")]
)
data class PlannedSetGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plannedExerciseId: Long,
    val orderIndex: Int,
    val setsCount: Int,
    val reps: Int,
    val weight: Double
)
