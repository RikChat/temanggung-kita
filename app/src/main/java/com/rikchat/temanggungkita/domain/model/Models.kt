package com.rikchat.temanggungkita.domain.model

/** 20 kecamatan Kabupaten Temanggung. Urutan chip mengikuti gambar referensi. */
val Districts = listOf(
    "Parakan", "Kranggan", "Bulu", "Kaloran", "Candiroto", "Temanggung", "Ngadirejo",
    "Kedu", "Tembarak", "Selopampang", "Pringsurat", "Jumo", "Gemawang", "Kandangan",
    "Kledung", "Bansari", "Tlogomulyo", "Tretep", "Bejen", "Wonoboyo"
)

val Categories = listOf(
    "Kejadian", "Info Warga", "Tanya Jawab", "Kehilangan", "Temuan", "Komunitas", "Budaya"
)

val FacilityTypes = listOf(
    "Tempat Ibadah", "Air Minum Gratis", "Toilet Aksesibel", "Ruang Laktasi",
    "Rest Area", "Posko", "Puskesmas", "Ruang Tenang", "Lainnya"
)

val ReportReasons = listOf(
    "Hoaks/Misinformasi", "SARA/Provokasi", "Spam/Iklan", "Doxxing/Privasi", "Konten Sensitif/Korban"
)

enum class SortMode(val label: String, val api: String) {
    BARU("Terbaru", "baru"),
    KONFIRMASI("Paling Dikonfirmasi", "konfirmasi"),
    DARURAT("Darurat Dulu", "darurat")
}

data class Post(
    val id: String,
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "",
    val kecamatan: String = "",
    val status: String = "",
    val urgent: Boolean = false,
    val photoUrl: String? = null,
    val created: Long = 0L,
    val confirmStill: Int = 0,
    val confirmDone: Int = 0,
    val myConfirm: String? = null,
    val commentCount: Int = 0,
    val bookmarked: Boolean = false,
    val pinned: Boolean = false,
    val hidden: Boolean = false,
    val reports: Int = 0
)

data class Comment(
    val id: String,
    val postId: String = "",
    val parentId: String? = null,
    val depth: Int = 0,
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val body: String = "",
    val upvotes: Int = 0,
    val myUpvote: Boolean = false,
    val created: Long = 0L,
    val hidden: Boolean = false
)

data class Facility(
    val id: String,
    val name: String = "",
    val type: String = "",
    val kecamatan: String = "",
    val address: String = "",
    val hours: String = "",
    val tags: List<String> = emptyList(),
    val verified: Boolean = false,
    val verifyOk: Int = 0,
    val verifyNo: Int = 0,
    val myVerify: Boolean? = null,
    val created: Long = 0L,
    val addedBy: String = ""
)

data class Me(
    val id: String = "",
    val username: String = "",
    val name: String = "",
    val email: String = "",
    val kecamatan: String = "",
    val bio: String = "",
    val isAdmin: Boolean = false,
    val badge: String = "",
    val points: Int = 0,
    val created: Long = 0L,
    val bookmarks: List<String> = emptyList(),
    val favKecamatan: List<String> = emptyList()
)

data class Notif(
    val id: String,
    val title: String = "",
    val body: String = "",
    val kind: String = "",
    val postId: String? = null,
    val read: Boolean = false,
    val created: Long = 0L
)

data class AdminUser(
    val id: String,
    val username: String = "",
    val name: String = "",
    val email: String = "",
    val kecamatan: String = "",
    val isAdmin: Boolean = false,
    val suspended: Boolean = false,
    val points: Int = 0,
    val created: Long = 0L
)

/** Normalisasi status dari backend ke label tampil. */
fun statusLabel(raw: String): String {
    val s = raw.lowercase()
    return when {
        s.contains("verif") -> "TERVERIFIKASI"
        s.contains("selesai") || s.contains("beres") || s.contains("done") -> "Selesai"
        s.contains("konfirmasi") || s.contains("pending") || s.contains("menunggu") -> "Butuh Konfirmasi"
        s.contains("aktif") || s.contains("active") || s.isBlank() -> "AKTIF"
        else -> raw
    }
}

fun isDoneStatus(raw: String): Boolean = statusLabel(raw) == "Selesai"

/** Waktu relatif Bahasa Indonesia, mis. "12 mnt lalu". */
fun relativeTime(created: Long, now: Long = System.currentTimeMillis()): String {
    if (created <= 0L) return ""
    val diff = (now - created).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes mnt lalu"
        minutes < 60 * 24 -> "${minutes / 60} jam lalu"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} hari lalu"
        else -> {
            val fmt = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("id", "ID"))
            fmt.format(java.util.Date(created))
        }
    }
}
