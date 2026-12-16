package dev.ronellsalunke.modellm.data.repository

sealed interface SyncError {
    data object NoNetwork : SyncError

    data class Api(
        val statusCode: Int? = null,
        val message: String,
    ) : SyncError

    data object EmptyResponse : SyncError
}

sealed interface SyncState {
    data object Idle : SyncState

    data object Running : SyncState

    data class Success(val syncedAt: Long) : SyncState

    data class Failed(val error: SyncError) : SyncState
}
