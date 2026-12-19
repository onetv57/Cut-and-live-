package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val aspectRatioId: String,
    val filterPresetId: String,
    val backgroundStyleId: String,
    val musicVolume: Float,
    val masterMute: Boolean,
    val clipsJson: String,
    val overlaysJson: String,
    val pipJson: String? = null,
    val bgmJson: String? = null,
    val sfxJson: String = "[]",
    val chromaKeyJson: String? = null,
    val linkedPrismScene: String,
    val updatedAtMs: Long
)
