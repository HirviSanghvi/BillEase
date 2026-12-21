package com.billease.sync

import android.content.Context
import com.billease.data.local.database.BillEaseDatabase
import com.billease.data.local.entity.SyncStatus
import com.billease.data.remote.AuthRepository
import com.billease.data.remote.FirestoreSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CloudBackupState(val label: String) {
    ALL_BACKED_UP("All Backed Up"),
    PENDING("Pending Sync"),
    OFFLINE_ONLY("Offline Mode (Local Saved)")
}

/**
 * Retries all unsynced local Room bills to Cloud Firestore when online.
 * Room always remains the primary source of truth.
 */
class OfflineSyncRunner(private val context: Context) {

    private val dao = BillEaseDatabase.getInstance(context).billEaseDao()
    private val authRepository = AuthRepository(context)
    private val syncManager = FirestoreSyncManager(context)

    suspend fun getBackupState(): CloudBackupState = withContext(Dispatchers.IO) {
        if (authRepository.currentUser == null) return@withContext CloudBackupState.OFFLINE_ONLY
        val pending = dao.getPendingSyncBills(SyncStatus.SYNCED)
        if (pending.isEmpty()) CloudBackupState.ALL_BACKED_UP else CloudBackupState.PENDING
    }

    suspend fun syncPendingBills(): Int = withContext(Dispatchers.IO) {
        val uid = authRepository.currentUser?.uid ?: return@withContext 0
        val pending = dao.getPendingSyncBills(SyncStatus.SYNCED)
        var syncedCount = 0

        for (bill in pending) {
            val full = dao.getBillWithItems(bill.billId) ?: continue
            val success = syncManager.syncBill(uid, full.bill, full.items)
            if (success) {
                dao.updateBill(full.bill.copy(syncStatus = SyncStatus.SYNCED))
                syncedCount++
            }
        }
        syncedCount
    }
}
