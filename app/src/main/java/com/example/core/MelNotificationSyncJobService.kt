package com.example.core

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.DmThreadDoc
import com.example.data.OwnerBroadcastDoc
import com.example.data.PublicProfileDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lightweight background JobService (no extra dependencies) that periodically wakes MelAI
 * when the app is closed or after reboot to check Firestore for new:
 * - Owner broadcasts (status server, pengumuman, info update)
 * - New APK release in appMeta/latestRelease
 * - Incoming MelChat DM threads
 */
class MelNotificationSyncJobService : JobService() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private var activeSync: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val appContext = applicationContext
        if (!OwnerNotificationHelper.canPostNotifications(appContext)) {
            return false
        }
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return false
        val myUid = currentUser.uid
        if (myUid.isBlank()) return false

        activeSync?.cancel()
        activeSync = serviceScope.launch {
            try {
                withTimeoutOrNull(25_000L) {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)

                    OwnerNotificationHelper.ensureChannel(appContext)
                    ChatNotificationHelper.ensureChannel(appContext)

                    // 1. Check latest APK release
                    runCatching {
                        val release = AppUpdateManager.fetchLatestReleaseOnce(db)
                        if (release != null) {
                            val installedCode = AppUpdateManager.getInstalledVersionCode(appContext)
                            OwnerNotificationHelper.postAppUpdateIfNew(appContext, release, installedCode)
                        }
                    }.onFailure { Log.w(TAG, "Background update check failed", it) }

                    // 2. Check latest owner broadcasts (server status, info owner, announcements)
                    runCatching {
                        val snap = db.collection("ownerBroadcasts")
                            .limit(10)
                            .get()
                            .await()
                        val latest = snap.toObjects(
                            OwnerBroadcastDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                        if (latest != null) {
                            OwnerNotificationHelper.postOwnerBroadcastIfNew(appContext, latest)
                        }
                    }.onFailure { Log.w(TAG, "Background broadcast check failed", it) }

                    // 3. Check incoming MelChat DM threads
                    runCatching {
                        val snap = db.collection("dmThreads")
                            .whereArrayContains("participantIds", myUid)
                            .get()
                            .await()
                        val threads = snap.toObjects(
                            DmThreadDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }

                        if (threads.isNotEmpty()) {
                            ChatNotificationHelper.seedExistingThreadsIfNeeded(appContext, myUid, threads)
                            for (thread in threads.take(5)) {
                                if (thread.lastSenderId.isNotBlank() && thread.lastSenderId != myUid) {
                                    val peerUid = thread.peerIdFor(myUid)
                                    val peerProfile = if (peerUid.isNotBlank()) {
                                        runCatching {
                                            db.collection("publicProfiles")
                                                .document(peerUid)
                                                .get()
                                                .await()
                                                .toObject(PublicProfileDoc::class.java)
                                        }.getOrNull()
                                    } else null
                                    ChatNotificationHelper.postIncomingMessageIfNew(
                                        context = appContext,
                                        myUid = myUid,
                                        thread = thread,
                                        peerProfile = peerProfile,
                                        isViewingThisPeerInForeground = false
                                    )
                                }
                            }
                        }
                    }.onFailure { Log.w(TAG, "Background DM check failed", it) }
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeSync?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceJob.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "MelNotifSyncJob"
        private const val JOB_ID = 7401
        private const val INTERVAL_MS = 15L * 60L * 1000L // Android minimum periodic interval (15 min)

        fun schedule(context: Context) {
            val appContext = context.applicationContext
            val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return

            val component = ComponentName(appContext, MelNotificationSyncJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(INTERVAL_MS)
                .setPersisted(true)
                .build()

            runCatching {
                val res = scheduler.schedule(info)
                if (res != JobScheduler.RESULT_SUCCESS) {
                    Log.w(TAG, "JobScheduler returned $res")
                }
            }.onFailure { Log.w(TAG, "Gagal menjadwalkan sync notifikasi", it) }
        }
    }
}
