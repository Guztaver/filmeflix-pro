package com.filmeflix.pro.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.filmeflix.pro.data.local.AppDatabase
import com.filmeflix.pro.data.local.entity.SyncQueueEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConnectivityRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO)

    init {
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = true
                scope.launch { processSyncQueue() }
            }

            override fun onLost(network: Network) {
                _isOnline.value = false
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, networkCallback)
    }

    private fun checkCurrentConnectivity(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun enqueueSyncAction(action: String, entityType: String, entityId: String, payload: String) {
        database.syncQueueDao().insertSyncItem(
            SyncQueueEntity(
                action = action,
                entityType = entityType,
                entityId = entityId,
                payload = payload
            )
        )
    }

    suspend fun processSyncQueue() {
        val pendingItems = database.syncQueueDao().getPendingSyncItems()
        for (item in pendingItems) {
            try {
                handleSyncItem(item)
                database.syncQueueDao().deleteSyncItem(item.id)
            } catch (e: Exception) {
                if (item.retryCount >= 3) {
                    database.syncQueueDao().deleteSyncItem(item.id)
                }
            }
        }
    }

    private suspend fun handleSyncItem(item: SyncQueueEntity) {
        when (item.action) {
            "TOGGLE_WATCHLIST" -> {
            }
        }
    }
}
