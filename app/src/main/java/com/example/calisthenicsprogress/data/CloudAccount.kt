package com.example.calisthenicsprogress.data

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.room.withTransaction
import androidx.work.*
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

private class MissingSave : Exception()
internal class WrongOwner : Exception()

internal class CloudAccount private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("cloud_save", Context.MODE_PRIVATE)
    private val clientId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    val configured = clientId != 0 && FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val store by lazy {
        FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build()).build()
        }
    }
    private val lock = Mutex()
    private val work by lazy { WorkManager.getInstance(context) }
    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    private val owner get() = prefs.getString("owner", null)
    private fun active() = configured && owner != null && auth.currentUser?.uid == owner &&
        prefs.getBoolean("enabled", false)
    val connected = MutableStateFlow(active())
    val lastSync = MutableStateFlow(prefs.getLong("last", 0))
    val message = MutableStateFlow(prefs.getString("message", "") ?: "")
    private fun status(value: String) {
        prefs.edit().putString("message", value).apply()
        message.value = value
    }

    private suspend fun google(activity: Activity) = CredentialManager.create(activity).let { manager ->
        val option = GetSignInWithGoogleOption.Builder(context.getString(clientId)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = manager.getCredential(activity, request).credential
        GoogleAuthProvider.getCredential(GoogleIdTokenCredential.createFrom(credential.data).idToken, null)
    }

    suspend fun connect(activity: Activity) = lock.withLock {
        val user = checkNotNull(auth.signInWithCredential(google(activity)).await().user)
        if (owner != null && owner != user.uid) {
            auth.signOut()
            throw WrongOwner()
        }
        check(prefs.edit().putString("owner", user.uid).putBoolean("enabled", true)
            .putBoolean("firstSync", true).commit())
        connected.value = true
        schedule()
    }

    fun schedule() {
        if (!active()) return
        work.enqueueUniquePeriodicWork("cloud-periodic", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<CloudWorker>(1, TimeUnit.HOURS).setConstraints(network).build())
        queue()
    }

    fun queue() {
        if (!active()) return
        status("Sync queued • waiting for connection")
        work.enqueueUniqueWork("cloud-now", ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<CloudWorker>().setConstraints(network)
                .setInitialDelay(2, TimeUnit.SECONDS).build())
    }

    private fun document(uid: String) = store.collection("trainingSaves").document(uid)

    suspend fun sync(): ListenableWorker.Result = lock.withLock {
        if (!active()) return@withLock ListenableWorker.Result.success()
        val uid = checkNotNull(owner)
        try {
            val db = AppDatabase.get(context)
            val local = db.withTransaction { db.progressDao().snapshot() }
            val ref = document(uid)
            val allowCreate = prefs.getBoolean("firstSync", false)
            val saved = store.runTransaction { tx ->
                val doc = tx.get(ref)
                if (!doc.exists() && !allowCreate) throw MissingSave()
                val remote = if (doc.exists()) {
                    require(doc.getLong("schema") == 1L)
                    CloudSave.unpack(checkNotNull(doc.getBlob("payload")).toBytes())
                } else null
                val merged = local.merge(remote ?: local)
                if (remote != merged) {
                    tx.set(ref, mapOf("schema" to 1L, "payload" to Blob.fromBytes(merged.pack()),
                        "updated" to FieldValue.serverTimestamp()))
                }
                merged
            }.await()
            check(active() && owner == uid)
            prefs.edit().putBoolean("firstSync", false).apply()
            db.restore(saved)
            lastSync.value = System.currentTimeMillis()
            prefs.edit().putLong("last", lastSync.value).apply()
            status("Synced")
            ListenableWorker.Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            when {
                generateSequence<Throwable>(e) { it.cause }.any { it is MissingSave } ->
                    status("Cloud save removed. Sign out and sign in again to start a new backup.")
                generateSequence<Throwable>(e) { it.cause }.any { it is SaveTooLarge } ->
                    status("Cloud save too large. Local data retained.")
                e is FirebaseFirestoreException && e.code in setOf(FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED, FirebaseFirestoreException.Code.ABORTED) -> {
                    status("Sync delayed • retrying")
                    return@withLock ListenableWorker.Result.retry()
                }
                else -> status("Sync failed. Check your account and Firebase settings. Local data retained.")
            }
            ListenableWorker.Result.failure()
        }
    }

    suspend fun disconnect(activity: Activity, delete: Boolean) = lock.withLock {
        val user = checkNotNull(auth.currentUser)
        check(user.uid == owner)
        if (delete) user.reauthenticate(google(activity)).await()
        check(prefs.edit().putBoolean("enabled", false).commit())
        work.cancelUniqueWork("cloud-periodic")
        work.cancelUniqueWork("cloud-now")
        if (delete) {
            status("Sync paused • retry deletion if interrupted")
            // Require online confirmation before removing the authentication account.
            store.runTransaction { tx -> tx.delete(document(user.uid)); true }.await()
            user.delete().await()
            check(prefs.edit().clear().commit())
            lastSync.value = 0
        }
        auth.signOut()
        connected.value = false
        status("")
        runCatching { CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest()) }
        Unit
    }

    companion object {
        @Volatile private var instance: CloudAccount? = null
        fun get(context: Context): CloudAccount = instance ?: synchronized(this) {
            instance ?: CloudAccount(context.applicationContext).also { instance = it }
        }
    }
}

class CloudWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork() = CloudAccount.get(applicationContext).sync()
}
