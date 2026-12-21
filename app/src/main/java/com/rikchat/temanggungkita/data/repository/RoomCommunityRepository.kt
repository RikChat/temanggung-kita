package com.rikchat.temanggungkita.data.repository

import com.rikchat.temanggungkita.data.local.*
import com.rikchat.temanggungkita.domain.model.AppResult
import com.rikchat.temanggungkita.domain.repository.CommunityRepository
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomCommunityRepository @Inject constructor(private val db: AppDatabase) : CommunityRepository {
    override fun posts() = db.postDao().observeAll()
    override fun comments() = db.commentDao().observeAll()
    override fun facilities() = db.facilityDao().observeAll()
    override fun notifications() = db.miscDao().observeNotifications()
    override fun profile() = db.miscDao().observeProfile()
    override fun pendingCount() = db.miscDao().observePendingCount()

    override suspend fun seedIfEmpty() {
        if (db.postDao().count() > 0) return
        val now = System.currentTimeMillis()
        fun p(id: String, t: String, b: String, c: String, d: String, s: String, a: String, h: Long, still: Int, done: Int, lat: Double, lng: Double, pinned: Boolean = false) =
            PostEntity(id, t, b, c, d, s, a, "sample-$id", now - h * 3600_000, lat, lng,
                tags = "contoh", confirmStill = still, confirmDone = done, pinned = pinned, isSample = true)
        db.postDao().insertAll(listOf(
            p("s1", "[Contoh] Pengumuman: posko informasi cuaca pegunungan", "Data contoh awal. Warga di jalur Candiroto–Ngadirejo harap waspada kabut tebal pagi hari, nyalakan lampu dan kurangi kecepatan.", "Info Warga", "Candiroto", "Terverifikasi", "Admin Temanggung Kita", 2, 18, 1, -7.258, 110.054, pinned = true),
            p("s2", "[Contoh] Pohon tumbang menutup sebagian jalan Parakan", "Data contoh. Satu lajur tertutup dekat pasar, kendaraan bergantian lewat. Petugas dan warga sedang membersihkan.", "Kejadian", "Parakan", "Aktif", "Warga Parakan", 1, 24, 2, -7.290, 110.092),
            p("s3", "[Contoh] Jalan licin dan berkabut arah Kledung", "Data contoh. Aspal basah, jarak pandang pendek. Mohon konfirmasi warga yang baru melintas.", "Kejadian", "Kledung", "Butuh Konfirmasi", "Warga Kledung", 3, 9, 4, -7.335, 110.020),
            p("s4", "[Contoh] Kehilangan dompet cokelat di Alun-alun Temanggung", "Data contoh. Berisi KTP atas nama disamarkan. Yang menemukan mohon titipkan ke pos keamanan alun-alun, jangan unggah foto KTP utuh.", "Kehilangan/Temuan", "Temanggung", "Aktif", "Warga Temanggung", 5, 3, 0, -7.316, 110.172),
            p("s5", "[Contoh] Tanya: jadwal pasar Kranggan hari ini?", "Data contoh. Apakah lapak sayur buka seperti biasa setelah hujan semalam?", "Tanya Jawab", "Kranggan", "Aktif", "Warga Kranggan", 6, 1, 0, -7.338, 110.210),
            p("s6", "[Contoh] Kerja bakti bersih sungai di Bulu", "Data contoh. Komunitas pemuda Bulu mengajak warga bersih-bersih bantaran sungai Ahad pagi, bawa sarung tangan sendiri.", "Komunitas/Budaya", "Bulu", "Terverifikasi", "Karang Taruna Bulu", 10, 15, 0, -7.355, 110.145),
            p("s7", "[Contoh] Antrean BBM mengular di Kaloran", "Data contoh. Antrean cukup panjang, mohon tidak menyerobot dan tetap tertib.", "Kejadian", "Kaloran", "Aktif", "Warga Kaloran", 4, 11, 3, -7.360, 110.265),
            p("s8", "[Contoh] Genangan sudah surut di Ngadirejo", "Data contoh. Genangan semalam sudah surut, jalan bisa dilewati normal.", "Kejadian", "Ngadirejo", "Selesai/Sudah Beres", "Warga Ngadirejo", 12, 2, 21, -7.205, 110.075)
        ))
        db.commentDao().insertAll(listOf(
            CommentEntity("c1", "s2", null, "Warga Parakan", "sample-c1", "Barusan lewat, masih bergantian tapi lancar.", now - 1800_000, upvotes = 6),
            CommentEntity("c2", "s2", "c1", "Relawan Temanggung", "sample-c2", "Terima kasih infonya, tim sudah di lokasi.", now - 1200_000, upvotes = 4, level = 1),
            CommentEntity("c3", "s3", null, "Pengendara Kedu", "sample-c3", "Kabut masih tebal di tanjakan, hati-hati.", now - 2400_000, upvotes = 3)
        ))
        fun f(id: String, n: String, t: String, d: String, addr: String, hours: String, tags: String, lat: Double, lng: Double, v: Int) =
            FacilityEntity(id, "[Contoh] $n", t, d, addr, hours, tags, lat, lng, verifiedCount = v, isSample = true)
        db.facilityDao().insertAll(listOf(
            f("f1", "Masjid Agung Temanggung", "Tempat Ibadah", "Temanggung", "Sekitar Alun-alun Temanggung", "04.00–21.00", "teduh, ramah lansia, kursi roda", -7.3165, 110.1718, 32),
            f("f2", "Titik Air Minum Gratis Alun-alun", "Air Minum Gratis", "Temanggung", "Sisi timur alun-alun", "06.00–18.00", "teduh", -7.3160, 110.1725, 18),
            f("f3", "Toilet Aksesibel Pasar Parakan", "Toilet Aksesibel", "Parakan", "Area pasar Parakan", "05.00–17.00", "kursi roda, ramah lansia", -7.2905, 110.0925, 12),
            f("f4", "Ruang Laktasi Puskesmas Kranggan", "Ruang Laktasi", "Kranggan", "Puskesmas Kranggan", "07.00–14.00", "teduh, ramah lansia", -7.3385, 110.2105, 9),
            f("f5", "Rest Area Jalur Candiroto", "Rest Area", "Candiroto", "Jalur Candiroto–Ngadirejo", "24 jam", "teduh, parkir luas", -7.2585, 110.0545, 21),
            f("f6", "Posko Informasi Ngadirejo", "Posko", "Ngadirejo", "Dekat kecamatan Ngadirejo", "24 jam saat darurat", "kursi roda, teduh", -7.2055, 110.0755, 14)
        ))
        db.miscDao().insertNotifications(listOf(
            NotificationEntity("n1", "Selamat datang di Temanggung Kita", "Data awal bertanda [Contoh]. Lengkapi profil dan pilih kecamatan favoritmu.", now - 3600_000, kind = "info"),
            NotificationEntity("n2", "Konfirmasi laporan", "Laporan contoh di Parakan mendapat konfirmasi warga baru.", now - 1800_000, kind = "konfirmasi")
        ))
        db.miscDao().upsertProfile(ProfileEntity())
    }

    override suspend fun createPost(post: PostEntity): AppResult<String> {
        // Rate limiting akun baru: maks 3 postingan / jam pertama pemakaian lokal.
        val since = System.currentTimeMillis() - 3600_000
        if (db.miscDao().recentPostCount(post.authorId, since) >= 3)
            return AppResult.Error("Terlalu sering posting. Coba lagi nanti (batas anti-spam akun baru).")
        db.postDao().upsert(post.copy(syncState = "pending"))
        notify("Postingan tersimpan offline", "\"${post.title}\" masuk antrean sinkronisasi.", "antrean")
        return AppResult.Success(post.id)
    }

    override suspend fun createFacility(facility: FacilityEntity): AppResult<String> {
        db.facilityDao().upsert(facility.copy(syncState = "pending"))
        return AppResult.Success(facility.id)
    }

    override suspend fun addComment(comment: CommentEntity): AppResult<String> {
        val since = System.currentTimeMillis() - 3600_000
        if (db.miscDao().recentCommentCount(comment.authorId, since) >= 20)
            return AppResult.Error("Terlalu sering berkomentar. Istirahat sebentar ya.")
        db.commentDao().upsert(comment.copy(syncState = "pending"))
        return AppResult.Success(comment.id)
    }

    override suspend fun confirm(post: PostEntity, userId: String, stillHappening: Boolean): AppResult<Unit> {
        val existing = db.miscDao().confirmation(post.id, userId)
        val kind = if (stillHappening) "still" else "done"
        if (existing?.kind == kind) return AppResult.Error("Kamu sudah memberi konfirmasi ini.")
        var dStill = 0; var dDone = 0
        if (existing?.kind == "still") dStill -= 1
        if (existing?.kind == "done") dDone -= 1
        if (stillHappening) dStill += 1 else dDone += 1
        val newStill = post.confirmStill + dStill
        val newDone = post.confirmDone + dDone
        val status = when {
            newDone >= 5 && newDone > newStill -> "Selesai/Sudah Beres"
            newStill >= 5 -> "Aktif"
            else -> post.status
        }
        db.miscDao().upsertConfirmation(ConfirmationEntity(post.id, userId, kind, System.currentTimeMillis()))
        db.postDao().applyConfirmation(post.id, dStill, dDone, status)
        return AppResult.Success(Unit)
    }

    override suspend fun report(postId: String, userId: String, reason: String): AppResult<Unit> {
        db.miscDao().insertReport(ReportEntity(UUID.randomUUID().toString(), postId, userId, reason, System.currentTimeMillis()))
        db.postDao().addReport(postId) // auto-hide pada >= 3 laporan
        notify("Laporan diterima", "Terima kasih, moderator akan meninjau postingan tersebut.", "moderasi")
        return AppResult.Success(Unit)
    }

    override suspend fun verifyFacility(facilityId: String, userId: String, stillValid: Boolean) {
        db.miscDao().upsertFacilityVerification(FacilityVerificationEntity(facilityId, userId, stillValid, System.currentTimeMillis()))
        db.facilityDao().addVerification(facilityId, if (stillValid) 1 else 0)
    }

    override suspend fun toggleBookmark(post: PostEntity) = db.postDao().setBookmark(post.id, !post.bookmarked)
    override suspend fun upvote(commentId: String) = db.commentDao().upvote(commentId)
    override suspend fun moderate(postId: String, moderation: String, pinned: Boolean) = db.postDao().moderate(postId, moderation, pinned)
    override suspend fun saveProfile(profile: ProfileEntity) = db.miscDao().upsertProfile(profile)
    override suspend fun markNotificationsRead() = db.miscDao().markAllRead()
    override suspend fun notify(title: String, body: String, kind: String) =
        db.miscDao().upsertNotification(NotificationEntity(UUID.randomUUID().toString(), title, body, System.currentTimeMillis(), kind = kind))
    override suspend fun deleteAccountData(authorId: String) {
        db.postDao().deleteByAuthor(authorId)
        db.miscDao().upsertProfile(ProfileEntity(name = "Warga Temanggung", email = ""))
    }
}
