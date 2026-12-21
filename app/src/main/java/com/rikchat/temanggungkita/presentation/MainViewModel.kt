package com.rikchat.temanggungkita.presentation

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rikchat.temanggungkita.data.local.AppDatabase
import com.rikchat.temanggungkita.data.local.CacheEntity
import com.rikchat.temanggungkita.data.local.QueuePostEntity
import com.rikchat.temanggungkita.data.remote.Api
import com.rikchat.temanggungkita.data.remote.ApiException
import com.rikchat.temanggungkita.domain.model.*
import com.rikchat.temanggungkita.notifications.NotifMode
import com.rikchat.temanggungkita.notifications.NotifPrefs
import com.rikchat.temanggungkita.notifications.NotificationHelper
import com.rikchat.temanggungkita.notifications.NotifyScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

enum class Tab { BERANDA, PETA, NOTIFIKASI, PROFIL }

data class UiState(
    val ready: Boolean = false,
    val token: String? = null,
    val me: Me? = null,
    val guest: Boolean = false,
    val tab: Tab = Tab.BERANDA,
    val showAuth: Boolean = false,
    val showCreate: Boolean = false,
    val showAdmin: Boolean = false,
    val detailId: String? = null,
    val detailPost: Post? = null,
    val detailComments: List<Comment> = emptyList(),
    val detailLoading: Boolean = false,
    val posts: List<Post> = emptyList(),
    val feedLoading: Boolean = false,
    val feedRefreshing: Boolean = false,
    val feedError: String? = null,
    val fromCache: Boolean = false,
    val kecamatan: String? = null,
    val category: String? = null,
    val query: String = "",
    val sort: SortMode = SortMode.BARU,
    val facilities: List<Facility> = emptyList(),
    val facilitiesLoading: Boolean = false,
    val facilitiesError: String? = null,
    val notifications: List<Notif> = emptyList(),
    val notifLoading: Boolean = false,
    val myPosts: List<Post> = emptyList(),
    val bookmarkedPosts: List<Post> = emptyList(),
    val profileLoading: Boolean = false,
    val adminPosts: List<Post> = emptyList(),
    val adminUsers: List<AdminUser> = emptyList(),
    val adminFacilities: List<Facility> = emptyList(),
    val adminLoading: Boolean = false,
    val queued: List<QueuePostEntity> = emptyList(),
    val dataSaver: Boolean = false,
    val notifEnabled: Boolean = true,
    val notifMode: NotifMode = NotifMode.SEMUA,
    val darkTheme: Boolean? = null,
    val ethicsAccepted: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null
) {
    val unread: Int get() = notifications.count { !it.read }
    val loggedIn: Boolean get() = token != null && me != null
}

@HiltViewModel
class MainViewModel @Inject constructor(
    app: Application,
    private val db: AppDatabase
) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("temanggung_kita", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        val token = prefs.getString("token", null)
        val meJson = prefs.getString("me", null)
        val me = meJson?.let { runCatching { Api.parseMe(JSONObject(it)) }.getOrNull() }
        _state.update {
            it.copy(
                ready = true,
                token = token,
                me = me,
                guest = token == null && prefs.getBoolean("guest", false),
                showAuth = token == null && !prefs.getBoolean("guest", false),
                dataSaver = prefs.getBoolean("dataSaver", false),
                notifEnabled = NotifPrefs(app).enabled,
                notifMode = NotifPrefs(app).mode,
                darkTheme = if (prefs.contains("darkTheme")) prefs.getBoolean("darkTheme", false) else null,
                ethicsAccepted = prefs.getBoolean("ethics", false)
            )
        }
        viewModelScope.launch {
            db.queueDao().observeAll().collect { q -> _state.update { it.copy(queued = q) } }
        }
        viewModelScope.launch {
            // Tampilkan cache dulu, lalu segarkan dari backend.
            db.cacheDao().get("feed")?.let { cached ->
                runCatching {
                    val posts = Api.postsOf(JSONObject(cached.json))
                    if (posts.isNotEmpty()) _state.update { it.copy(posts = posts, fromCache = true) }
                }
            }
            db.cacheDao().get("facilities")?.let { cached ->
                runCatching {
                    val list = Api.facilitiesOf(JSONObject(cached.json))
                    if (list.isNotEmpty()) _state.update { it.copy(facilities = list) }
                }
            }
            if (token != null) refreshMe()
            loadFeed()
            loadFacilities()
            if (token != null) loadNotifications()
            flushQueue()
        }
    }

    private fun saveSession(token: String, me: Me) {
        prefs.edit().putString("token", token).putBoolean("guest", false).apply()
        saveMe(me)
    }

    private fun saveMe(me: Me) {
        val o = JSONObject()
            .put("id", me.id).put("username", me.username).put("name", me.name)
            .put("email", me.email).put("kecamatan", me.kecamatan).put("bio", me.bio)
            .put("isAdmin", me.isAdmin).put("badge", me.badge).put("points", me.points)
            .put("created", me.created)
            .put("bookmarks", JSONArray(me.bookmarks))
            .put("favKecamatan", JSONArray(me.favKecamatan))
        prefs.edit().putString("me", o.toString()).apply()
    }

    private fun errText(e: Throwable): String = when (e) {
        is ApiException -> e.message ?: "Terjadi kesalahan."
        is IOException -> "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi."
        else -> e.message ?: "Terjadi kesalahan. Coba lagi."
    }

    fun showMessage(msg: String?) = _state.update { it.copy(message = msg) }
    fun setTab(tab: Tab) {
        _state.update { it.copy(tab = tab, detailId = null, showAdmin = false) }
        when (tab) {
            Tab.NOTIFIKASI -> if (_state.value.loggedIn) loadNotifications()
            Tab.PROFIL -> if (_state.value.loggedIn) loadProfileExtras()
            Tab.PETA -> if (_state.value.facilities.isEmpty()) loadFacilities()
            Tab.BERANDA -> Unit
        }
    }

    fun openAuth() = _state.update { it.copy(showAuth = true) }
    fun closeAuth() = _state.update { it.copy(showAuth = false) }
    fun continueAsGuest() {
        prefs.edit().putBoolean("guest", true).apply()
        _state.update { it.copy(guest = true, showAuth = false) }
    }

    /** Aksi yang butuh akun: tamu diarahkan masuk dulu. */
    fun requireLogin(): Boolean {
        if (_state.value.loggedIn) return true
        _state.update { it.copy(showAuth = true, message = "Masuk dulu ya, supaya bisa ikut berpartisipasi.") }
        return false
    }

    fun login(identifier: String, password: String) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val json = Api.call(
                    "login",
                    JSONObject().put("identifier", identifier.trim()).put("password", password)
                )
                val token = Api.tokenOf(json)
                val me = Api.meOf(json) ?: throw ApiException("Data akun tidak terbaca dari server.")
                if (token.isBlank()) throw ApiException("Sesi tidak diterima dari server. Coba lagi.")
                saveSession(token, me)
                _state.update {
                    it.copy(busy = false, token = token, me = me, guest = false, showAuth = false,
                        message = "Selamat datang, ${me.name.ifBlank { me.username }}!")
                }
                afterLogin()
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    fun register(username: String, name: String, email: String, password: String, kecamatan: String) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val json = Api.call(
                    "register",
                    JSONObject()
                        .put("username", username.trim())
                        .put("name", name.trim())
                        .put("email", email.trim())
                        .put("password", password)
                        .put("kecamatan", kecamatan)
                )
                val token = Api.tokenOf(json)
                val me = Api.meOf(json) ?: throw ApiException("Data akun tidak terbaca dari server.")
                if (token.isBlank()) throw ApiException("Sesi tidak diterima dari server. Coba lagi.")
                saveSession(token, me)
                _state.update {
                    it.copy(busy = false, token = token, me = me, guest = false, showAuth = false,
                        message = "Akun dibuat. Selamat datang di Temanggung Kita, ${me.name}!")
                }
                afterLogin()
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    private fun afterLogin() {
        loadFeed()
        loadFacilities()
        loadNotifications()
        flushQueue()
    }

    fun logout() {
        prefs.edit().remove("token").remove("me").putBoolean("guest", true).apply()
        _state.update {
            it.copy(token = null, me = null, guest = true, notifications = emptyList(),
                myPosts = emptyList(), bookmarkedPosts = emptyList(), tab = Tab.BERANDA,
                showAdmin = false, message = "Sudah keluar. Sampai jumpa lagi!")
        }
        loadFeed()
    }

    private suspend fun refreshMe() {
        val token = _state.value.token ?: return
        try {
            val json = Api.call("me", JSONObject().put("token", token))
            Api.meOf(json)?.let { me ->
                saveMe(me)
                _state.update { it.copy(me = me) }
            }
        } catch (e: ApiException) {
            if (e.httpCode == 401 || e.httpCode == 403) {
                prefs.edit().remove("token").remove("me").apply()
                _state.update {
                    it.copy(token = null, me = null, showAuth = true,
                        message = "Sesi berakhir, silakan masuk lagi.")
                }
            }
        } catch (_: Exception) {
            // Offline: tetap pakai sesi tersimpan.
        }
    }

    // ---------- Feed ----------
    fun setKecamatan(k: String?) {
        _state.update { it.copy(kecamatan = k) }
        loadFeed()
    }

    fun setCategory(c: String?) {
        _state.update { it.copy(category = c) }
        loadFeed()
    }

    fun setSort(sort: SortMode) {
        _state.update { it.copy(sort = sort) }
        loadFeed()
    }

    fun search(q: String) {
        _state.update { it.copy(query = q) }
        loadFeed()
    }

    fun loadFeed(refreshing: Boolean = false) {
        val s = _state.value
        _state.update {
            it.copy(
                feedLoading = !refreshing && it.posts.isEmpty(),
                feedRefreshing = refreshing
            )
        }
        viewModelScope.launch {
            try {
                val fields = JSONObject().put("sort", s.sort.api)
                s.token?.let { fields.put("token", it) }
                s.kecamatan?.let { fields.put("kecamatan", it) }
                s.category?.let { fields.put("category", it) }
                if (s.query.isNotBlank()) fields.put("q", s.query.trim())
                val json = Api.call("feed", fields)
                val posts = Api.postsOf(json).filter { !it.hidden }
                _state.update {
                    it.copy(posts = posts, feedLoading = false, feedRefreshing = false,
                        feedError = null, fromCache = false)
                }
                if (s.kecamatan == null && s.category == null && s.query.isBlank()) {
                    db.cacheDao().put(CacheEntity("feed", json.toString()))
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(feedLoading = false, feedRefreshing = false,
                        feedError = if (it.posts.isEmpty()) errText(e) else null,
                        message = if (it.posts.isNotEmpty()) errText(e) else it.message)
                }
            }
        }
    }

    // ---------- Detail ----------
    fun openDetail(id: String) {
        val known = _state.value.posts.firstOrNull { it.id == id }
            ?: _state.value.myPosts.firstOrNull { it.id == id }
            ?: _state.value.bookmarkedPosts.firstOrNull { it.id == id }
        _state.update {
            it.copy(detailId = id, detailPost = known, detailComments = emptyList(),
                detailLoading = true)
        }
        viewModelScope.launch {
            try {
                val fields = JSONObject().put("id", id)
                _state.value.token?.let { fields.put("token", it) }
                val json = Api.call("postDetail", fields)
                val post = json.optJSONObject("post")?.let { Api.parsePost(it) } ?: known
                _state.update {
                    if (it.detailId == id) it.copy(
                        detailPost = post,
                        detailComments = Api.commentsOf(json).filter { c -> !c.hidden },
                        detailLoading = false
                    ) else it
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(detailLoading = false,
                        message = if (known == null) errText(e) else it.message,
                        feedError = if (known == null) errText(e) else it.feedError)
                }
            }
        }
    }

    fun closeDetail() = _state.update { it.copy(detailId = null, detailPost = null, detailComments = emptyList()) }

    private fun patchPost(updated: Post) {
        _state.update { s ->
            s.copy(
                posts = s.posts.map { if (it.id == updated.id) updated else it },
                myPosts = s.myPosts.map { if (it.id == updated.id) updated else it },
                bookmarkedPosts = s.bookmarkedPosts.map { if (it.id == updated.id) updated else it },
                detailPost = if (s.detailPost?.id == updated.id) updated else s.detailPost
            )
        }
    }

    private fun findPost(id: String): Post? {
        val s = _state.value
        return s.detailPost?.takeIf { it.id == id }
            ?: s.posts.firstOrNull { it.id == id }
            ?: s.myPosts.firstOrNull { it.id == id }
            ?: s.bookmarkedPosts.firstOrNull { it.id == id }
    }

    fun confirm(postId: String, kind: String) {
        if (!requireLogin()) return
        val token = _state.value.token ?: return
        val post = findPost(postId) ?: return
        if (post.myConfirm == kind) return
        // Optimistis
        val prev = post.myConfirm
        var still = post.confirmStill
        var done = post.confirmDone
        if (prev == "still") still = (still - 1).coerceAtLeast(0)
        if (prev == "done") done = (done - 1).coerceAtLeast(0)
        if (kind == "still") still++ else done++
        patchPost(post.copy(confirmStill = still, confirmDone = done, myConfirm = kind))
        viewModelScope.launch {
            try {
                val json = Api.call(
                    "confirm",
                    JSONObject().put("token", token).put("postId", postId).put("kind", kind)
                )
                json.optJSONObject("post")?.let { patchPost(Api.parsePost(it)) }
            } catch (e: Exception) {
                patchPost(post)
                showMessage(errText(e))
            }
        }
    }

    fun toggleBookmark(postId: String) {
        if (!requireLogin()) return
        val token = _state.value.token ?: return
        val post = findPost(postId) ?: return
        patchPost(post.copy(bookmarked = !post.bookmarked))
        viewModelScope.launch {
            try {
                Api.call("bookmark", JSONObject().put("token", token).put("postId", postId))
                refreshMe()
            } catch (e: Exception) {
                patchPost(post)
                showMessage(errText(e))
            }
        }
    }

    fun report(postId: String, reason: String) {
        if (!requireLogin()) return
        val token = _state.value.token ?: return
        viewModelScope.launch {
            try {
                Api.call(
                    "report",
                    JSONObject().put("token", token).put("postId", postId).put("reason", reason)
                )
                showMessage("Terima kasih, laporan terkirim. Moderator akan meninjau postingan ini.")
            } catch (e: Exception) {
                showMessage(errText(e))
            }
        }
    }

    fun deletePost(postId: String) {
        val token = _state.value.token ?: return
        viewModelScope.launch {
            try {
                Api.call("deletePost", JSONObject().put("token", token).put("id", postId))
                _state.update { s ->
                    s.copy(
                        posts = s.posts.filter { it.id != postId },
                        myPosts = s.myPosts.filter { it.id != postId },
                        bookmarkedPosts = s.bookmarkedPosts.filter { it.id != postId },
                        detailId = if (s.detailId == postId) null else s.detailId,
                        detailPost = if (s.detailId == postId) null else s.detailPost,
                        message = "Postingan dihapus."
                    )
                }
            } catch (e: Exception) {
                showMessage(errText(e))
            }
        }
    }

    fun addComment(postId: String, parentId: String?, body: String, onDone: () -> Unit) {
        if (!requireLogin()) return
        val token = _state.value.token ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val fields = JSONObject().put("token", token).put("postId", postId).put("body", body.trim())
                parentId?.let { fields.put("parentId", it) }
                val json = Api.call("comment", fields)
                val created = json.optJSONObject("comment")?.let { Api.parseComment(it) }
                _state.update { it.copy(busy = false) }
                onDone()
                if (created != null && _state.value.detailId == postId) {
                    _state.update { s ->
                        s.copy(
                            detailComments = s.detailComments + created,
                            detailPost = s.detailPost?.copy(commentCount = s.detailPost.commentCount + 1)
                        )
                    }
                } else {
                    openDetail(postId)
                }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    fun upvoteComment(commentId: String) {
        if (!requireLogin()) return
        val token = _state.value.token ?: return
        val comment = _state.value.detailComments.firstOrNull { it.id == commentId } ?: return
        _state.update { s ->
            s.copy(detailComments = s.detailComments.map {
                if (it.id == commentId) it.copy(
                    upvotes = it.upvotes + if (it.myUpvote) -1 else 1,
                    myUpvote = !it.myUpvote
                ) else it
            })
        }
        viewModelScope.launch {
            try {
                Api.call(
                    "upvoteComment",
                    JSONObject().put("token", token).put("commentId", commentId)
                )
            } catch (e: Exception) {
                _state.update { s ->
                    s.copy(detailComments = s.detailComments.map {
                        if (it.id == commentId) comment else it
                    })
                }
                showMessage(errText(e))
            }
        }
    }

    // ---------- Buat postingan + antrean offline ----------
    fun openCreate() {
        if (!requireLogin()) return
        _state.update { it.copy(showCreate = true) }
    }

    fun closeCreate() = _state.update { it.copy(showCreate = false) }

    fun acceptEthics() {
        prefs.edit().putBoolean("ethics", true).apply()
        _state.update { it.copy(ethicsAccepted = true) }
    }

    fun createPost(
        title: String, body: String, category: String, kecamatan: String,
        urgent: Boolean, photoBase64: String?
    ) {
        val token = _state.value.token ?: return
        if (_state.value.busy) return
        val payload = JSONObject()
            .put("token", token)
            .put("title", title.trim())
            .put("body", body.trim())
            .put("category", category)
            .put("kecamatan", kecamatan)
            .put("urgent", urgent)
        photoBase64?.let { payload.put("photoBase64", it) }
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val json = Api.call("createPost", payload)
                val post = json.optJSONObject("post")?.let { Api.parsePost(it) }
                _state.update { s ->
                    s.copy(
                        busy = false, showCreate = false, tab = Tab.BERANDA,
                        posts = if (post != null) listOf(post) + s.posts.filter { it.id != post.id } else s.posts,
                        message = "Postingan terkirim. Terima kasih sudah berbagi info!"
                    )
                }
                loadFeed()
            } catch (e: ApiException) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            } catch (e: IOException) {
                // Offline: masuk antrean, terkirim otomatis saat online.
                db.queueDao().insert(
                    QueuePostEntity(
                        id = UUID.randomUUID().toString(),
                        payloadJson = payload.toString(),
                        title = title.trim()
                    )
                )
                _state.update {
                    it.copy(busy = false, showCreate = false,
                        message = "Sedang offline. Postingan masuk antrean dan terkirim otomatis saat online.")
                }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    fun flushQueue() {
        viewModelScope.launch {
            val queued = db.queueDao().all()
            if (queued.isEmpty()) return@launch
            var sent = 0
            for (item in queued) {
                try {
                    Api.call("createPost", JSONObject(item.payloadJson))
                    db.queueDao().delete(item)
                    sent++
                } catch (e: ApiException) {
                    // Ditolak server (mis. validasi): buang agar tidak macet selamanya.
                    db.queueDao().delete(item)
                    showMessage("Postingan antrean \"${item.title}\" ditolak server: ${e.message}")
                } catch (_: IOException) {
                    break // masih offline
                } catch (_: Exception) {
                    break
                }
            }
            if (sent > 0) {
                showMessage("$sent postingan antrean terkirim.")
                loadFeed()
            }
        }
    }

    fun deleteQueued(id: String) {
        viewModelScope.launch {
            db.queueDao().all().firstOrNull { it.id == id }?.let { db.queueDao().delete(it) }
        }
    }

    // ---------- Fasilitas ----------
    fun loadFacilities() {
        _state.update { it.copy(facilitiesLoading = it.facilities.isEmpty()) }
        viewModelScope.launch {
            try {
                val fields = JSONObject()
                _state.value.token?.let { fields.put("token", it) }
                val json = Api.call("facilities", fields)
                _state.update {
                    it.copy(facilities = Api.facilitiesOf(json), facilitiesLoading = false,
                        facilitiesError = null)
                }
                db.cacheDao().put(CacheEntity("facilities", json.toString()))
            } catch (e: Exception) {
                _state.update {
                    it.copy(facilitiesLoading = false,
                        facilitiesError = if (it.facilities.isEmpty()) errText(e) else null,
                        message = if (it.facilities.isNotEmpty()) errText(e) else it.message)
                }
            }
        }
    }

    fun addFacility(
        name: String, type: String, kecamatan: String, address: String,
        hours: String, tags: List<String>, onDone: () -> Unit
    ) {
        if (!requireLogin()) return
        val token = _state.value.token ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                Api.call(
                    "addFacility",
                    JSONObject().put("token", token).put("name", name.trim()).put("type", type)
                        .put("kecamatan", kecamatan).put("address", address.trim())
                        .put("hours", hours.trim()).put("tags", JSONArray(tags))
                )
                _state.update { it.copy(busy = false, message = "Titik fasilitas ditambahkan. Terima kasih!") }
                onDone()
                loadFacilities()
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    fun verifyFacility(id: String, ok: Boolean) {
        if (!requireLogin()) return
        val token = _state.value.token ?: return
        val facility = _state.value.facilities.firstOrNull { it.id == id } ?: return
        _state.update { s ->
            s.copy(facilities = s.facilities.map {
                if (it.id == id) it.copy(
                    myVerify = ok,
                    verifyOk = it.verifyOk + if (ok && it.myVerify != true) 1 else 0,
                    verifyNo = it.verifyNo + if (!ok && it.myVerify != false) 1 else 0
                ) else it
            })
        }
        viewModelScope.launch {
            try {
                Api.call(
                    "verifyFacility",
                    JSONObject().put("token", token).put("id", id).put("ok", ok)
                )
                showMessage(if (ok) "Terima kasih, ditandai masih sesuai." else "Terima kasih, ditandai sudah berubah.")
            } catch (e: Exception) {
                _state.update { s ->
                    s.copy(facilities = s.facilities.map { if (it.id == id) facility else it })
                }
                showMessage(errText(e))
            }
        }
    }

    // ---------- Notifikasi ----------
    fun loadNotifications() {
        val token = _state.value.token ?: return
        _state.update { it.copy(notifLoading = it.notifications.isEmpty()) }
        viewModelScope.launch {
            try {
                val json = Api.call("notifications", JSONObject().put("token", token))
                _state.update { it.copy(notifications = Api.notifsOf(json), notifLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(notifLoading = false, message = errText(e)) }
            }
        }
    }

    fun markAllRead() {
        val token = _state.value.token ?: return
        _state.update { s -> s.copy(notifications = s.notifications.map { it.copy(read = true) }) }
        viewModelScope.launch {
            try {
                Api.call("markRead", JSONObject().put("token", token))
            } catch (e: Exception) {
                showMessage(errText(e))
            }
        }
    }

    // ---------- Profil ----------
    fun loadProfileExtras() {
        val s = _state.value
        val me = s.me ?: return
        val token = s.token ?: return
        _state.update { it.copy(profileLoading = true) }
        viewModelScope.launch {
            try {
                refreshMe()
                val json = Api.call("feed", JSONObject().put("token", token).put("sort", "baru"))
                val all = Api.postsOf(json)
                val mine = all.filter { it.authorId == me.id || it.authorUsername == me.username }
                val bookmarkIds = (_state.value.me?.bookmarks ?: me.bookmarks).toSet()
                val bookmarked = all.filter { it.id in bookmarkIds || it.bookmarked }.toMutableList()
                // Bookmark yang tidak ada di feed: ambil detailnya satu-satu (maks 20).
                val missing = bookmarkIds.filter { id -> bookmarked.none { it.id == id } }.take(20)
                for (id in missing) {
                    runCatching {
                        val detail = Api.call(
                            "postDetail",
                            JSONObject().put("token", token).put("id", id)
                        )
                        detail.optJSONObject("post")?.let { bookmarked.add(Api.parsePost(it)) }
                    }
                }
                _state.update {
                    it.copy(myPosts = mine, bookmarkedPosts = bookmarked, profileLoading = false)
                }
            } catch (e: Exception) {
                _state.update { it.copy(profileLoading = false, message = errText(e)) }
            }
        }
    }

    fun updateProfile(name: String, kecamatan: String, bio: String, favKecamatan: List<String>) {
        val token = _state.value.token ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val json = Api.call(
                    "updateProfile",
                    JSONObject().put("token", token).put("name", name.trim())
                        .put("kecamatan", kecamatan).put("bio", bio.trim())
                        .put("favKecamatan", JSONArray(favKecamatan))
                )
                val me = Api.meOf(json)
                if (me != null) {
                    saveMe(me)
                    _state.update { it.copy(me = me) }
                } else {
                    refreshMe()
                }
                _state.update { it.copy(busy = false, message = "Profil diperbarui.") }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, onDone: () -> Unit) {
        val token = _state.value.token ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                Api.call(
                    "changePassword",
                    JSONObject().put("token", token).put("oldPassword", oldPassword)
                        .put("newPassword", newPassword)
                )
                _state.update { it.copy(busy = false, message = "Kata sandi berhasil diganti.") }
                onDone()
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    fun deleteAccount(password: String) {
        val token = _state.value.token ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                Api.call(
                    "deleteAccount",
                    JSONObject().put("token", token).put("password", password)
                )
                prefs.edit().remove("token").remove("me").putBoolean("guest", true).apply()
                db.cacheDao().clear()
                db.queueDao().clear()
                _state.update {
                    it.copy(busy = false, token = null, me = null, guest = true,
                        notifications = emptyList(), myPosts = emptyList(),
                        bookmarkedPosts = emptyList(), tab = Tab.BERANDA, showAdmin = false,
                        message = "Akun dihapus. Terima kasih sudah bersama Temanggung Kita.")
                }
                loadFeed()
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = errText(e)) }
            }
        }
    }

    fun exportJson(): String {
        val s = _state.value
        val me = s.me
        val root = JSONObject()
        root.put("aplikasi", "Temanggung Kita")
        root.put("diekspor", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
            .format(java.util.Date()))
        if (me != null) {
            root.put("profil", JSONObject()
                .put("username", me.username).put("name", me.name).put("email", me.email)
                .put("kecamatan", me.kecamatan).put("bio", me.bio).put("badge", me.badge)
                .put("points", me.points).put("favKecamatan", JSONArray(me.favKecamatan)))
        }
        fun postJson(p: Post) = JSONObject()
            .put("id", p.id).put("title", p.title).put("body", p.body)
            .put("category", p.category).put("kecamatan", p.kecamatan)
            .put("status", p.status).put("urgent", p.urgent).put("created", p.created)
        root.put("postinganSaya", JSONArray(s.myPosts.map { postJson(it) }))
        root.put("bookmark", JSONArray(s.bookmarkedPosts.map { postJson(it) }))
        return root.toString(2)
    }

    // ---------- Admin ----------
    fun openAdmin() {
        _state.update { it.copy(showAdmin = true) }
        loadAdmin()
    }

    fun closeAdmin() = _state.update { it.copy(showAdmin = false) }

    fun loadAdmin() {
        val token = _state.value.token ?: return
        _state.update { it.copy(adminLoading = true) }
        viewModelScope.launch {
            try {
                val json = Api.call("adminList", JSONObject().put("token", token))
                _state.update {
                    it.copy(
                        adminPosts = Api.postsOf(json),
                        adminUsers = Api.usersOf(json),
                        adminFacilities = Api.facilitiesOf(json),
                        adminLoading = false
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(adminLoading = false, message = errText(e)) }
            }
        }
    }

    fun adminAction(action: String, postId: String? = null, userId: String? = null, facilityId: String? = null) {
        val token = _state.value.token ?: return
        viewModelScope.launch {
            try {
                val fields = JSONObject().put("token", token).put("action", action)
                postId?.let { fields.put("postId", it) }
                userId?.let { fields.put("userId", it) }
                facilityId?.let { fields.put("facilityId", it) }
                fields.put("adminAction", action)
                Api.call("adminAction", fields)
                showMessage("Tindakan admin \"$action\" berhasil.")
                loadAdmin()
                loadFeed()
            } catch (e: Exception) {
                showMessage(errText(e))
            }
        }
    }

    // ---------- Pengaturan ----------
    // ---------- Pengaturan notifikasi Android ----------
    fun setNotifEnabled(value: Boolean) {
        val app = getApplication<Application>()
        NotifPrefs(app).enabled = value
        _state.update { it.copy(notifEnabled = value) }
        if (value) {
            NotifyScheduler.schedule(app)
            NotifyScheduler.checkNow(app)
        } else {
            NotifyScheduler.cancel(app)
        }
    }

    fun setNotifMode(mode: NotifMode) {
        NotifPrefs(getApplication()).mode = mode
        _state.update { it.copy(notifMode = mode) }
    }

    /** Tombol Tes Notifikasi di Profil: membuktikan notifikasi sampai di HP. */
    fun testNotification() {
        val app = getApplication<Application>()
        val shown = NotificationHelper.show(
            app, NotificationHelper.idFor("tes:${System.currentTimeMillis()}"),
            "Temanggung Kita",
            "Tes berhasil. Notifikasi kabar warga akan muncul seperti ini."
        )
        showMessage(
            if (shown) "Notifikasi tes terkirim, periksa bilah notifikasi HP."
            else "Izin notifikasi belum diberikan. Izinkan dulu di pengaturan HP."
        )
    }

    /** Ketukan notifikasi Android: buka postingan terkait / tab Notifikasi. */
    fun handleNotificationIntent(postId: String?, tab: String?) {
        if (postId.isNullOrBlank() && tab == null) return
        _state.update { it.copy(showAuth = false, showCreate = false, showAdmin = false) }
        when {
            !postId.isNullOrBlank() -> openDetail(postId)
            tab == "NOTIFIKASI" -> setTab(Tab.NOTIFIKASI)
        }
    }

    fun setDataSaver(value: Boolean) {
        prefs.edit().putBoolean("dataSaver", value).apply()
        _state.update { it.copy(dataSaver = value) }
    }

    fun setDarkTheme(value: Boolean?) {
        if (value == null) prefs.edit().remove("darkTheme").apply()
        else prefs.edit().putBoolean("darkTheme", value).apply()
        _state.update { it.copy(darkTheme = value) }
    }
}
