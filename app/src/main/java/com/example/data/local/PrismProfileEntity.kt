package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prism_profiles")
data class PrismProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val host: String,
    val port: Int,
    val password: String,
    val defaultMediaSource: String,
    val defaultTextSource: String,
    val lastConnectedMs: Long
)
