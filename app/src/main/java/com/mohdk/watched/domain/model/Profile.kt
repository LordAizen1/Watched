package com.mohdk.watched.domain.model

/** The local profile (no accounts in v1): a display name and an optional avatar file path. */
data class Profile(
    val displayName: String,
    val avatarPath: String?,
)
