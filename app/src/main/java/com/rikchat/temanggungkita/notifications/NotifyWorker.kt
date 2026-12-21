package com.rikchat.temanggungkita.notifications

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rikchat.temanggungkita.data.remote.Api
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Pemeriksaan latar belakang berkala (tanpa FCM/Firebase): Android mengizinkan
 * WorkManager berkala paling cepat 15 menit, dan penghemat baterai bisa
 * menundanya lebih lama — jadi notifikasi bisa terlambat beberapa menit.
 */
class NotifyWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = NotifPrefs(applicationContext)
        if (!prefs.enabled) return Result.success()
        return try {
            checkNewPosts(prefs)
            if (prefs.mode == NotifMode.SEMUA) checkAccountNotifs(prefs)
            Result.success()
        } catch (e: Exception) {
            // Jaringan/server bermasalah: coba lagi nanti dengan jeda membesar.
            Result.retry()
        }
    }

    private suspend fun checkNewPosts(prefs: NotifPrefs) {
        val fields = JSONObject().put("sort", "baru")
        prefs.token?.let { fields.put("token", it) }
        val posts = Api.postsOf(Api.call("feed", fields)).filter { !it.hidden }
        val (myId, myUsername) = prefs.myIdentity()
        val fresh = NotifLogic.newPosts(
            posts, prefs.seenPostIds(), myId, myUsername, prefs.postBaselineDone
        )
        // Catat dulu sebelum menampilkan agar tidak pernah dobel.
        prefs.saveSeenPosts(NotifLogic.mergeSeen(prefs.seenPostIds(), posts.map { it.id }))
        prefs.postBaselineDone = true

        fresh.take(NotifLogic.MAX_PER_RUN).forEach { post ->
            val who = post.authorName.ifBlank { post.authorUsername }.ifBlank { "Warga" }
            val where = post.kecamatan.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
            NotificationHelper.show(
                applicationContext,
                NotificationHelper.idFor("post:${post.id}"),
                "Kabar baru di Temanggung Kita",
                "${post.title.ifBlank { post.body }.take(120)}\n$who$where",
                postId = post.id
            )
        }
        val rest = fresh.size - NotifLogic.MAX_PER_RUN
        if (rest > 0) {
            NotificationHelper.show(
                applicationContext,
                NotificationHelper.idFor("post:summary:${fresh.first().id}"),
                "Kabar baru di Temanggung Kita",
                "Ada $rest kabar warga baru lainnya. Ketuk untuk melihat."
            )
        }
    }

    private suspend fun checkAccountNotifs(prefs: NotifPrefs) {
        val token = prefs.token ?: return // tamu: tidak ada notifikasi akun
        val notifs = Api.notifsOf(
            Api.call("notifications", JSONObject().put("token", token))
        )
        val fresh = NotifLogic.newNotifs(notifs, prefs.seenNotifIds(), prefs.notifBaselineDone)
        prefs.saveSeenNotifs(NotifLogic.mergeSeen(prefs.seenNotifIds(), notifs.map { it.id }))
        prefs.notifBaselineDone = true

        fresh.take(NotifLogic.MAX_PER_RUN).forEach { notif ->
            NotificationHelper.show(
                applicationContext,
                NotificationHelper.idFor("notif:${notif.id}"),
                notif.title.ifBlank { "Temanggung Kita" },
                notif.body.ifBlank { "Ada kabar baru untukmu." },
                postId = notif.postId
            )
        }
        val rest = fresh.size - NotifLogic.MAX_PER_RUN
        if (rest > 0) {
            NotificationHelper.show(
                applicationContext,
                NotificationHelper.idFor("notif:summary:${fresh.first().id}"),
                "Temanggung Kita",
                "Ada $rest notifikasi baru lainnya. Ketuk untuk melihat."
            )
        }
    }
}

object NotifyScheduler {
    private const val PERIODIC_NAME = "temanggung-kita-notifikasi"
    private const val ONCE_NAME = "temanggung-kita-notifikasi-sekali"

    private fun constraints() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Jadwal berkala 15 menit (terpendek yang diizinkan Android). */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<NotifyWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_NAME, ExistingPeriodicWorkPolicy.UPDATE, request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_NAME)
    }

    /** Periksa sekali sekarang juga (mis. setelah aplikasi dibuka/diizinkan). */
    fun checkNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<NotifyWorker>()
            .setConstraints(constraints())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            ONCE_NAME, ExistingWorkPolicy.REPLACE, request
        )
    }
}
