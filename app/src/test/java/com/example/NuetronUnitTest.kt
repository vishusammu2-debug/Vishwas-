package com.example

import androidx.compose.ui.unit.LayoutDirection
import com.example.i18n.NuetronLanguages
import com.example.market.EducationalIndicators
import com.example.payments.UpiPaymentHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuetronUnitTest {

    @Test
    fun all17IndianLanguages_arePreservedAndFunctional() {
        assertEquals(17, NuetronLanguages.all17Languages.size)
        assertTrue(NuetronLanguages.all17Languages.any { it.code == "kn-IN" && it.englishName == "Kannada" })
        assertEquals(LayoutDirection.Rtl, NuetronLanguages.layoutDirectionFor("ur-IN"))
        assertEquals(LayoutDirection.Ltr, NuetronLanguages.layoutDirectionFor("kn-IN"))

        val ukLabels = NuetronLanguages.labelsFor("kn-IN", uttaraKannada = true)
        assertTrue(ukLabels.greeting.contains("ಐತಿ"))

        NuetronLanguages.all17Languages.forEach { lang ->
            val labels = NuetronLanguages.labelsFor(lang.code, uttaraKannada = false)
            assertTrue(labels.navHome.isNotBlank())
            assertTrue(labels.greeting.isNotBlank())
        }
    }

    @Test
    fun voiceLanguageSwitch_detectsTargetIndianLanguage() {
        val switched = NuetronLanguages.detectVoiceLanguageSwitch("Switch language to Kannada")
        assertNotNull(switched)
        assertEquals("kn-IN", switched?.code)

        val hindiSwitched = NuetronLanguages.detectVoiceLanguageSwitch("Speak in Hindi")
        assertNotNull(hindiSwitched)
        assertEquals("hi-IN", hindiSwitched?.code)
    }

    @Test
    fun educationalIndicators_computeAccurateSmaAndRsi() {
        val prices = List(16) { idx -> 100.0 + idx * 2.0 }
        val sma = EducationalIndicators.computeSma(prices, 7)
        val rsi = EducationalIndicators.computeRsi(prices, 14)
        assertNotNull(sma)
        assertEquals(124.0, sma!!, 0.001)
        assertNotNull(rsi)
        assertEquals(100.0, rsi!!, 0.001)
    }

    @Test
    fun upiHelper_generatesUniqueRefsAndValidQrMatrix() {
        val ref1 = UpiPaymentHelper.generateTransactionRef()
        val ref2 = UpiPaymentHelper.generateTransactionRef()
        assertNotEquals(ref1, ref2)
        assertTrue(ref1.startsWith("NTR_"))

        val matrix = UpiPaymentHelper.buildVisualQrMatrix("upi://pay?pa=nuetron.sandbox@upi&am=199.00&cu=INR")
        assertEquals(25, matrix.size)
        // Top-left finder corner (0,0) and center (3,3) must be filled
        assertTrue(matrix[0][0])
        assertTrue(matrix[3][3])
    }
}
