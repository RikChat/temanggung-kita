package com.rikchat.temanggungkita.notifications

import android.content.Context
import android.content.SharedPreferences

/** Pengaturan + ingatan anti-duplikat notifikasi, satu berkas prefs aplikasi. */
class NotifPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("temanggung_kita", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var mode: NotifMode
        get() = if (prefs.getString(KEY_MODE, NotifMode.SEMUA.name) == NotifMode.POSTINGAN_SAJA.name)
            NotifMode.POSTINGAN_SAJA else NotifMode.SEMUA
        set(value) = prefs.edit().putString(KEY_MODE, value.name).apply()

    val token: String? get() = prefs.getString("token", null)

    /** ID + username akun yang sedang masuk (dari cache "me"), kosong bila tamu. */
    fun myIdentity(): Pair<String, String> {
        val raw = prefs.getString("me", null) ?: return "" to ""
        return runCatching {
            val o = org.json.JSONObject(raw)
            o.optString("id") to o.optString("username")
        }.getOrDefault("" to "")
    }

    var postBaselineDone: Boolean
        get() = prefs.getBoolean(KEY_POST_BASELINE, false)
        set(value) = prefs.edit().putBoolean(KEY_POST_BASELINE, value).apply()

    var notifBaselineDone: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_BASELINE, false)
        set(value) = prefs.edit().putBoolean(KEY_NOTIF_BASELINE, value).apply()

    fun seenPostIds(): Set<String> = prefs.getStringSet(KEY_SEEN_POSTS, emptySet()) ?: emptySet()
    fun seenNotifIds(): Set<String> = prefs.getStringSet(KEY_SEEN_NOTIFS, emptySet()) ?: emptySet()

    fun saveSeenPosts(ids: Set<String>) =
        prefs.edit().putStringSet(KEY_SEEN_POSTS, ids).apply()

    fun saveSeenNotifs(ids: Set<String>) =
        prefs.edit().putStringSet(KEY_SEEN_NOTIFS, ids).apply()

    companion object {
        private const val KEY_ENABLED = "notifEnabled"
        private const val KEY_MODE = "notifMode"
        private const val KEY_POST_BASELINE = "notifPostBaseline"
        private const val KEY_NOTIF_BASELINE = "notifNotifBaseline"
        private const val KEY_SEEN_POSTS = "notifSeenPostIds"
        private const val KEY_SEEN_NOTIFS = "notifSeenNotifIds"
    }
}
