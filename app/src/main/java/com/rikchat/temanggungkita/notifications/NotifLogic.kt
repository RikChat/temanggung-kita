package com.rikchat.temanggungkita.notifications

import com.rikchat.temanggungkita.domain.model.Notif
import com.rikchat.temanggungkita.domain.model.Post

/** Pilihan cakupan notifikasi di Profil. */
enum class NotifMode { SEMUA, POSTINGAN_SAJA }

/**
 * Logika murni anti-duplikat notifikasi (diuji unit test).
 * Aturan: pemeriksaan pertama hanya mencatat garis dasar (tidak membanjiri
 * pengguna dengan kabar lama), postingan sendiri tidak pernah dinotifikasi,
 * dan ID yang sudah terlihat tidak dinotifikasi lagi.
 */
object NotifLogic {
    const val MAX_SEEN = 300
    const val MAX_PER_RUN = 3

    fun newPosts(
        posts: List<Post>,
        seenIds: Set<String>,
        myId: String,
        myUsername: String,
        baselineDone: Boolean
    ): List<Post> {
        if (!baselineDone) return emptyList()
        return posts.filter { post ->
            post.id.isNotBlank() &&
                post.id !in seenIds &&
                !post.hidden &&
                !(myId.isNotBlank() && post.authorId == myId) &&
                !(myUsername.isNotBlank() && post.authorUsername == myUsername)
        }
    }

    fun newNotifs(
        notifs: List<Notif>,
        seenIds: Set<String>,
        baselineDone: Boolean
    ): List<Notif> {
        if (!baselineDone) return emptyList()
        return notifs.filter { it.id.isNotBlank() && it.id !in seenIds }
    }

    /** Gabung ID lama + baru, simpan paling banyak [MAX_SEEN] yang terbaru. */
    fun mergeSeen(old: Collection<String>, fresh: Collection<String>): Set<String> {
        val merged = LinkedHashSet<String>()
        merged.addAll(old)
        merged.addAll(fresh.filter { it.isNotBlank() })
        if (merged.size <= MAX_SEEN) return merged
        return merged.drop(merged.size - MAX_SEEN).toSet()
    }
}
