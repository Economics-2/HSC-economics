package com.example

import com.example.data.EconBanglaCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExampleUnitTest {

    @Test
    fun `all 36 curated flashcards and 12 essay prompts have Bangla translations`() {
        assertEquals(36, EconBanglaCatalog.flashcardTranslations.size)
        for (i in 1..18) {
            val p1Key = "fc_p1_%02d".format(i)
            val p2Key = "fc_p2_%02d".format(i)
            assertTrue("Missing $p1Key", EconBanglaCatalog.flashcardTranslations.containsKey(p1Key))
            assertTrue("Missing $p2Key", EconBanglaCatalog.flashcardTranslations.containsKey(p2Key))
        }

        assertEquals(12, EconBanglaCatalog.essayTranslations.size)
        for (i in 1..6) {
            val p1Key = "essay_p1_%02d".format(i)
            val p2Key = "essay_p2_%02d".format(i)
            assertTrue("Missing $p1Key", EconBanglaCatalog.essayTranslations.containsKey(p1Key))
            assertTrue("Missing $p2Key", EconBanglaCatalog.essayTranslations.containsKey(p2Key))
        }
    }

    @Test
    fun `all 500 Bangla MCQ assets exist with all expected IDs`() {
        val assetDir = listOf("src/main/assets", "app/src/main/assets")
            .map { File(it) }
            .first { it.exists() }

        val files = listOf(
            Triple("paper1_mcqs_1_bn.json", "p1_", 1..125),
            Triple("paper1_mcqs_2_bn.json", "p1_", 126..250),
            Triple("paper2_mcqs_1_bn.json", "p2_", 1..125),
            Triple("paper2_mcqs_2_bn.json", "p2_", 126..250)
        )

        var total = 0
        for ((fileName, prefix, range) in files) {
            val text = File(assetDir, fileName).readText()
            for (n in range) {
                val id = "$prefix%03d".format(n)
                assertTrue("Missing $id in $fileName", text.contains("\"$id\""))
                total++
            }
            assertTrue("Missing optionsBn in $fileName", text.contains("\"optionsBn\""))
        }
        assertEquals(500, total)
    }

    @Test
    fun `UI string dictionaries cover both EN and BN`() {
        val en = AppStrings.get(AppLanguage.EN)
        val bn = AppStrings.get(AppLanguage.BN)
        assertEquals("EconHSC", en.appName)
        assertEquals("EconHSC", bn.appName)
        assertTrue(bn.navHome.isNotBlank() && bn.navHome != en.navHome)
        assertEquals(4, bn.tutorSuggestions.size)
        assertTrue(en.searchMcqHint.isNotBlank() && bn.searchMcqHint.isNotBlank())
        assertTrue(en.jumpGridTitle.isNotBlank() && bn.jumpGridTitle.isNotBlank())
        assertTrue(en.shuffleDeck.isNotBlank() && bn.shuffleDeck.isNotBlank())
        assertTrue(en.insertTemplate.isNotBlank() && bn.insertTemplate.isNotBlank())
        assertTrue(en.essayTemplateText.isNotBlank() && bn.essayTemplateText.isNotBlank())
    }
}
