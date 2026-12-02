package dev.eugenem.randnotify.model

import kotlinx.serialization.Serializable

@Serializable
data class SoundItem(
    val id: String,
    val displayName: String,
    val fileName: String,
    val durationMs: Long,
    val addedAt: Long,
)
