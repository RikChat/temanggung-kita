package com.rikchat.temanggungkita.domain.model

val Districts = listOf(
    "Temanggung", "Parakan", "Kranggan", "Kaloran", "Bulu", "Candiroto", "Ngadirejo",
    "Kedu", "Tembarak", "Selopampang", "Pringsurat", "Jumo", "Gemawang", "Kandangan",
    "Kledung", "Bansari", "Tlogomulyo", "Tretep", "Bejen", "Wonoboyo"
)
val Categories = listOf("Kejadian", "Info Warga", "Tanya Jawab", "Kehilangan/Temuan", "Komunitas/Budaya", "Fasilitas")
val PostStatuses = listOf("Aktif", "Butuh Konfirmasi", "Selesai/Sudah Beres", "Terverifikasi")
val FacilityTypes = listOf("Tempat Ibadah", "Air Minum Gratis", "Toilet Aksesibel", "Ruang Laktasi", "Rest Area", "Posko")
val ReportReasons = listOf("Hoaks/Misinformasi", "SARA/Provokasi", "Spam/Iklan", "Doxxing/Privasi", "Konten Sensitif/Korban")

enum class SortMode(val label: String) { TERBARU("Terbaru"), TERKONFIRMASI("Paling Dikonfirmasi"), DARURAT("Darurat") }

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val queuedOffline: Boolean = false) : AppResult<Nothing>
}
