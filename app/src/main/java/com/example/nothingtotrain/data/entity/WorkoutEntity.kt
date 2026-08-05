package com.example.nothingtotrain.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workouts",
    indices = [Index(value = ["date"], unique = true)]
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val categoryName: String = "",
    val status: String,
    val startedAt: Long? = null,
    val finishedAt: Long? = null
)
