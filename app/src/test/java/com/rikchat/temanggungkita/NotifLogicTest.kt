package com.rikchat.temanggungkita

import com.rikchat.temanggungkita.domain.model.Notif
import com.rikchat.temanggungkita.domain.model.Post
import com.rikchat.temanggungkita.notifications.NotifLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotifLogicTest {
    private fun post(id: String, authorId: String = "u2", username: String = "warga") =
        Post(id = id, authorId = authorId, authorUsername = username, title = "Kabar $id")

    @Test fun firstCheckIsBaselineOnly() {
        val fresh = NotifLogic.newPosts(
            listOf(post("1"), post("2")), emptySet(), "u1", "saya", baselineDone = false
        )
        assertTrue(fresh.isEmpty())
        assertTrue(
            NotifLogic.newNotifs(listOf(Notif(id = "n1")), emptySet(), baselineDone = false)
                .isEmpty()
        )
    }

    @Test fun seenAndOwnPostsAreNotNotified() {
        val posts = listOf(
            post("1"),                                   // sudah terlihat
            post("2", authorId = "u1", username = "saya"), // postingan sendiri
            post("3", authorId = "u9", username = "saya"), // username sendiri
            post("4")                                    // baru dari warga
        )
        val fresh = NotifLogic.newPosts(posts, setOf("1"), "u1", "saya", baselineDone = true)
        assertEquals(listOf("4"), fresh.map { it.id })
    }

    @Test fun guestSeesAllNewPosts() {
        val fresh = NotifLogic.newPosts(
            listOf(post("1"), post("2")), setOf("1"), "", "", baselineDone = true
        )
        assertEquals(listOf("2"), fresh.map { it.id })
    }

    @Test fun hiddenPostsSkipped() {
        val fresh = NotifLogic.newPosts(
            listOf(post("1").copy(hidden = true)), emptySet(), "u1", "saya", baselineDone = true
        )
        assertTrue(fresh.isEmpty())
    }

    @Test fun newNotifsExcludeSeen() {
        val notifs = listOf(Notif(id = "n1"), Notif(id = "n2"), Notif(id = ""))
        val fresh = NotifLogic.newNotifs(notifs, setOf("n1"), baselineDone = true)
        assertEquals(listOf("n2"), fresh.map { it.id })
    }

    @Test fun mergeSeenCapsAndKeepsNewest() {
        val old = (1..NotifLogic.MAX_SEEN).map { "id$it" }
        val merged = NotifLogic.mergeSeen(old, listOf("baru1", "baru2", ""))
        assertEquals(NotifLogic.MAX_SEEN, merged.size)
        assertTrue("baru1" in merged && "baru2" in merged)
        assertTrue("id1" !in merged)
    }
}
