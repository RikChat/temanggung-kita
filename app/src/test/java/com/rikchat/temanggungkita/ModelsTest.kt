package com.rikchat.temanggungkita

import com.rikchat.temanggungkita.domain.model.Categories
import com.rikchat.temanggungkita.domain.model.Districts
import com.rikchat.temanggungkita.domain.model.FacilityTypes
import com.rikchat.temanggungkita.domain.model.ReportReasons
import com.rikchat.temanggungkita.domain.model.SortMode
import com.rikchat.temanggungkita.domain.model.isDoneStatus
import com.rikchat.temanggungkita.domain.model.relativeTime
import com.rikchat.temanggungkita.domain.model.statusLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test fun districtsCoverAll20Kecamatan() {
        assertEquals(20, Districts.size)
        assertEquals(20, Districts.toSet().size)
        assertTrue(
            Districts.containsAll(
                listOf(
                    "Temanggung", "Parakan", "Kranggan", "Kaloran", "Bulu", "Candiroto",
                    "Ngadirejo", "Wonoboyo", "Tretep", "Pringsurat"
                )
            )
        )
        // Urutan chip mengikuti gambar referensi.
        assertEquals(listOf("Parakan", "Kranggan", "Bulu", "Kaloran", "Candiroto"),
            Districts.take(5))
    }

    @Test fun categoriesMatchReference() {
        assertEquals(
            listOf(
                "Kejadian", "Info Warga", "Tanya Jawab", "Kehilangan",
                "Temuan", "Komunitas", "Budaya"
            ),
            Categories
        )
    }

    @Test fun facilitiesAndReportReasonsComplete() {
        assertTrue(
            FacilityTypes.containsAll(
                listOf(
                    "Tempat Ibadah", "Air Minum Gratis", "Toilet Aksesibel",
                    "Ruang Laktasi", "Rest Area", "Posko"
                )
            )
        )
        assertEquals(5, ReportReasons.size)
    }

    @Test fun sortModesUseBackendValues() {
        assertEquals(listOf("baru", "konfirmasi", "darurat"), SortMode.entries.map { it.api })
    }

    @Test fun statusNormalization() {
        assertEquals("AKTIF", statusLabel("aktif"))
        assertEquals("AKTIF", statusLabel(""))
        assertEquals("TERVERIFIKASI", statusLabel("terverifikasi"))
        assertEquals("Butuh Konfirmasi", statusLabel("butuh_konfirmasi"))
        assertEquals("Selesai", statusLabel("selesai"))
        assertTrue(isDoneStatus("Sudah Beres"))
    }

    @Test fun relativeTimeIndonesian() {
        val now = 1_700_000_000_000L
        assertEquals("baru saja", relativeTime(now - 10_000, now))
        assertEquals("12 mnt lalu", relativeTime(now - 12 * 60_000, now))
        assertEquals("1 jam lalu", relativeTime(now - 60 * 60_000, now))
        assertEquals("2 hari lalu", relativeTime(now - 2 * 24 * 60 * 60_000, now))
        assertEquals("", relativeTime(0, now))
    }
}
