package com.rikchat.temanggungkita.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rikchat.temanggungkita.data.local.*
import com.rikchat.temanggungkita.domain.model.AppResult
import com.rikchat.temanggungkita.domain.model.SortMode
import com.rikchat.temanggungkita.domain.repository.CommunityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class UiState(
    val loading: Boolean = true,
    val posts: List<PostEntity> = emptyList(),
    val comments: List<CommentEntity> = emptyList(),
    val facilities: List<FacilityEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val profile: ProfileEntity = ProfileEntity(),
    val pendingCount: Int = 0,
    val query: String = "",
    val district: String? = null,
    val category: String? = null,
    val sort: SortMode = SortMode.TERBARU,
    val message: String? = null
) {
    val userId: String get() = "local-" + profile.email.ifBlank { profile.name }.lowercase().replace(" ", "-")
    val visiblePosts: List<PostEntity> get() {
        var list = posts.filter { it.moderation == "approved" || it.moderation == "pending" }
        if (district != null) list = list.filter { it.district == district }
        if (category != null) list = list.filter { it.category == category }
        if (query.isNotBlank()) {
            val q = query.lowercase()
            list = list.filter { (it.title + it.body + it.district + it.tags).lowercase().contains(q) }
        }
        return when (sort) {
            SortMode.TERBARU -> list.sortedWith(compareByDescending<PostEntity> { it.pinned }.thenByDescending { it.createdAt })
            SortMode.TERKONFIRMASI -> list.sortedWith(compareByDescending<PostEntity> { it.pinned }.thenByDescending { it.confirmStill + it.confirmDone })
            SortMode.DARURAT -> list.sortedWith(
                compareByDescending<PostEntity> { it.pinned }
                    .thenByDescending { it.category == "Kejadian" && it.status == "Aktif" }
                    .thenByDescending { it.confirmStill }
                    .thenByDescending { it.createdAt }
            )
        }
    }
}

@HiltViewModel
class MainViewModel @Inject constructor(private val repo: CommunityRepository) : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.seedIfEmpty()
            delay(600) // skeleton loading singkat
            _state.update { it.copy(loading = false) }
        }
        viewModelScope.launch { repo.posts().collect { v -> _state.update { it.copy(posts = v) } } }
        viewModelScope.launch { repo.comments().collect { v -> _state.update { it.copy(comments = v) } } }
        viewModelScope.launch { repo.facilities().collect { v -> _state.update { it.copy(facilities = v) } } }
        viewModelScope.launch { repo.notifications().collect { v -> _state.update { it.copy(notifications = v) } } }
        viewModelScope.launch { repo.profile().collect { v -> if (v != null) _state.update { it.copy(profile = v) } } }
        viewModelScope.launch { repo.pendingCount().collect { v -> _state.update { it.copy(pendingCount = v) } } }
    }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun setDistrict(d: String?) = _state.update { it.copy(district = d) }
    fun setCategory(c: String?) = _state.update { it.copy(category = c) }
    fun setSort(s: SortMode) = _state.update { it.copy(sort = s) }
    fun clearMessage() = _state.update { it.copy(message = null) }
    private fun show(msg: String) = _state.update { it.copy(message = msg) }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            delay(500)
            _state.update { it.copy(loading = false, message = "Data lokal terbaru ditampilkan. Sinkronisasi server menunggu Supabase tersambung.") }
        }
    }

    fun createPost(title: String, body: String, category: String, district: String, status: String, photoUris: List<String>, onDone: () -> Unit) {
        val s = _state.value
        if (s.profile.suspended) { show("Akun sedang disuspend moderator."); return }
        viewModelScope.launch {
            val post = PostEntity(
                id = UUID.randomUUID().toString(), title = title, body = body, category = category,
                district = district, status = status, authorName = s.profile.name, authorId = s.userId,
                createdAt = System.currentTimeMillis(),
                // Pin perkiraan tingkat kecamatan (privacy mask), bukan alamat eksak.
                lat = -7.316 + (district.hashCode() % 100) / 2000.0,
                lng = 110.172 + (district.hashCode() % 100) / 2000.0,
                photoUris = photoUris.joinToString("|"),
                moderation = if (category == "Kejadian") "pending" else "approved"
            )
            when (val r = repo.createPost(post)) {
                is AppResult.Success -> { show("Postingan tersimpan dan masuk antrean offline."); onDone() }
                is AppResult.Error -> show(r.message)
            }
        }
    }

    fun createFacility(name: String, type: String, district: String, hours: String, tags: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.createFacility(FacilityEntity(UUID.randomUUID().toString(), name, type, district,
                "Titik ditambahkan warga, perlu verifikasi", hours, tags, -7.316, 110.172))
            show("Titik fasilitas tersimpan dan masuk antrean offline."); onDone()
        }
    }

    fun addComment(postId: String, parentId: String?, level: Int, body: String) {
        if (body.isBlank()) return
        val s = _state.value
        viewModelScope.launch {
            val r = repo.addComment(CommentEntity(UUID.randomUUID().toString(), postId, parentId,
                s.profile.name, s.userId, body, System.currentTimeMillis(), level = minOf(level, 2)))
            if (r is AppResult.Error) show(r.message)
        }
    }

    fun confirm(post: PostEntity, still: Boolean) = viewModelScope.launch {
        when (val r = repo.confirm(post, _state.value.userId, still)) {
            is AppResult.Success -> show(if (still) "Konfirmasi \"masih terjadi\" tercatat." else "Konfirmasi \"sudah beres\" tercatat.")
            is AppResult.Error -> show(r.message)
        }
    }

    fun report(postId: String, reason: String) = viewModelScope.launch {
        repo.report(postId, _state.value.userId, reason); show("Laporan terkirim. Postingan auto-hide bila mencapai 3 laporan.")
    }

    fun verifyFacility(id: String, valid: Boolean) = viewModelScope.launch {
        repo.verifyFacility(id, _state.value.userId, valid); show("Terima kasih, verifikasi fasilitas tercatat.")
    }

    fun toggleBookmark(post: PostEntity) = viewModelScope.launch { repo.toggleBookmark(post) }
    fun upvote(commentId: String) = viewModelScope.launch { repo.upvote(commentId) }
    fun moderate(post: PostEntity, moderation: String, pinned: Boolean = post.pinned) = viewModelScope.launch {
        repo.moderate(post.id, moderation, pinned); show("Moderasi disimpan: $moderation")
    }
    fun saveProfile(profile: ProfileEntity) = viewModelScope.launch { repo.saveProfile(profile); show("Profil tersimpan.") }
    fun markNotificationsRead() = viewModelScope.launch { repo.markNotificationsRead() }
    fun deleteAccount() = viewModelScope.launch {
        repo.deleteAccountData(_state.value.userId); show("Data akun lokal dihapus.")
    }
}
