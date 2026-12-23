package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "key_effect_overrides")
data class KeyOverrideEntity(
    @PrimaryKey val keyId: String,
    val effectId: String,
)
