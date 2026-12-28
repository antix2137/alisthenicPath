package com.example.calisthenicsprogress.data

/**
 * Cloud sync is deliberately disabled in this offline-first milestone.
 * A real provider (for example Firebase) can implement this interface later.
 * Until then, all user data stays on this device in Room.
 */
interface CloudSync {
    suspend fun upload(progress: List<UserProgress>)
    suspend fun download(): List<UserProgress>
}

class OfflineOnlySync : CloudSync {
    override suspend fun upload(progress: List<UserProgress>) = Unit
    override suspend fun download(): List<UserProgress> = emptyList()
}
