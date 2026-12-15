package com.nimbus.browser.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Bookmark(
    val id: String,
    val title: String,
    val url: String,
    val folder: String = "",
    val createdAt: Long = 0L,
)

@Serializable
data class HistoryEntry(
    val id: String,
    val title: String,
    val url: String,
    val visitedAt: Long,
)

@Serializable
data class PersistedTab(
    val id: String,
    val url: String,
    val title: String,
)

@Serializable
data class PersistedSession(
    val tabs: List<PersistedTab> = emptyList(),
    val activeId: String? = null,
)
