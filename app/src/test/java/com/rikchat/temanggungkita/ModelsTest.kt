package com.rikchat.temanggungkita

import com.rikchat.temanggungkita.domain.model.Categories
import com.rikchat.temanggungkita.domain.model.Districts
import com.rikchat.temanggungkita.domain.model.FacilityTypes
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test fun districtsCoverTemanggung() {
        assertTrue(Districts.containsAll(listOf("Temanggung", "Parakan", "Kranggan", "Kaloran", "Bulu", "Candiroto", "Ngadirejo")))
    }
    @Test fun categoriesAndFacilitiesComplete() {
        assertTrue(Categories.size >= 6)
        assertTrue(FacilityTypes.containsAll(listOf("Tempat Ibadah", "Air Minum Gratis", "Toilet Aksesibel", "Ruang Laktasi", "Rest Area", "Posko")))
    }
}
