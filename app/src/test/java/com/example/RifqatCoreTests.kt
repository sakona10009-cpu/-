package com.example

import com.example.data.local.SupplicationCatalog
import com.example.domain.model.MemorizationStatus
import com.example.domain.model.ReaderGroup
import com.example.domain.model.RepeatMode
import com.example.domain.model.deterministicPairId
import com.example.notifications.EncouragementMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RifqatCoreTests {

    @Test
    fun supplicationCatalog_containsAuthenticDuaSabahAndKumayl() {
        val sups = SupplicationCatalog.defaultSupplications()
        assertEquals(2, sups.size)
        assertEquals("دعاء الصباح", sups[0].title)
        assertEquals("دعاء كميل", sups[1].title)

        val sabahSections = SupplicationCatalog.duaSabahSections()
        val kumaylSections = SupplicationCatalog.duaKumaylSections()

        assertEquals(13, sabahSections.size)
        assertEquals(28, kumaylSections.size)
        assertTrue(sabahSections.first().arabicTextWithTashkeel.contains("دَلَعَ لِسَانَ الصَّبَاحِ"))
        assertTrue(kumaylSections.first().arabicTextWithTashkeel.contains("بِرَحْمَتِكَ الَّتِي وَسِعَتْ كُلَّ شَيْءٍ"))
        assertTrue(sups.all { it.sourceName.contains("مفاتيح الجنان") })
    }

    @Test
    fun stripTashkeel_removesDiacriticsPreservingLetters() {
        val withTashkeel = "اَللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"
        val plain = SupplicationCatalog.stripTashkeel(withTashkeel)
        assertEquals("اللهم صل على محمد", plain)
    }

    @Test
    fun defaultReaders_hamadAbuAliIsFirstAndNoFakeRecitersSeeded() {
        val readers = SupplicationCatalog.defaultReaders()
        assertEquals(1, readers.size)
        assertEquals("حمد أبو علي", readers.first().name)
        assertEquals(ReaderGroup.HAMAD_ABU_ALI.name, readers.first().groupType)
        assertEquals(1, readers.first().featuredOrder)
    }

    @Test
    fun deterministicPairId_isOrderIndependent() {
        assertEquals("a_uid_b_uid", deterministicPairId("a_uid", "b_uid"))
        assertEquals("a_uid_b_uid", deterministicPairId("b_uid", "a_uid"))
    }

    @Test
    fun encouragementMessages_matchRequiredArabicCopy() {
        assertEquals("فتح الله عليك، أتممت أول مقطع من الدعاء", EncouragementMessages.FIRST_SECTION_READ_MSG)
        assertEquals("أحسنت، بدأت أول خطوة في رحلة الحفظ", EncouragementMessages.FIRST_MEMORIZED_MSG)
        assertEquals("أتممت دعاء الصباح، تقبّل الله منك", EncouragementMessages.COMPLETED_SABAH_MSG)
        assertEquals("إنجاز جميل، أكملت دعاء كميل", EncouragementMessages.COMPLETED_KUMAYL_MSG)
        assertEquals("استمرارك في المراجعة يساعدك على تثبيت الحفظ", EncouragementMessages.COMPLETED_REVIEW_MSG)
        assertEquals("أحسنت، أنجزت هدفك لهذا الأسبوع", EncouragementMessages.WEEKLY_GOAL_MSG)
    }

    @Test
    fun enums_handleUnknownValuesSafelyWithoutThrowing() {
        assertEquals(ReaderGroup.HAMAD_ABU_ALI, ReaderGroup.fromRaw("UNKNOWN"))
        assertEquals(MemorizationStatus.UNREAD, MemorizationStatus.fromRaw(null))
        assertEquals(RepeatMode.NONE, RepeatMode.fromRaw("INVALID"))
        assertFalse(MemorizationStatus.READ == MemorizationStatus.MEMORIZED)
    }
}
