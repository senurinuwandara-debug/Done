package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "effect_presets")
data class EffectPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val effectIdsCsv: String,
    val primaryEffectId: String,
    val speed: Float,
    val brightness: Float,
    val intensity: Float,
    val primaryColorArgb: Int,
    val secondaryColorArgb: Int,
    val applyScopeId: String,
    val createdAt: Long = System.currentTimeMillis(),
)
