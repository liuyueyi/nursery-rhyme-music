package com.hui.littlepiano

import java.util.Locale
import org.junit.Test
import org.junit.Assert.*

class LanguageTest {
    @Test fun newLocalesCoverTheWholeInterfaceAndCatalog() {
        val root = java.io.File("src/main/res")
        fun keys(folder: String) = Regex("name=\"([a-z_0-9]+)\"").findAll(
            root.resolve("$folder/strings.xml").readText()).map { it.groupValues[1] }.toSet()
        val expected = keys("values")
        for (lang in listOf("ko","fr","de","es")) {
            val locale = Locale.forLanguageTag(lang)
            assertEquals(lang,uiLocale(lang, Locale.CHINA).language)
            assertEquals(lang,uiLocale("system",locale).language)
            assertEquals(expected, keys("values-$lang"))
            assertTrue(root.resolve("raw-$lang/sample_credits.txt").isFile)
            for ((key, text) in catalogNames) {
                val translated = text.local(key,locale)
                assertTrue(key,translated.isNotBlank() && translated != key)
            }
        }
        assertEquals(14,songbook35.count { it.kind=="民歌" })
        assertEquals(10,songbook35.count { it.kind.endsWith("童谣") })
        assertEquals(12,songbook35.count { it.kind=="世界名曲" })
    }

    @Test fun languagesAndSystemFallback() {
        assertEquals(Locale.CHINA,uiLocale(null, Locale.ENGLISH))
        assertEquals(Locale.TAIWAN,uiLocale("system",Locale.forLanguageTag("zh-Hant-HK")))
        assertEquals(Locale.JAPAN,uiLocale("system",Locale.JAPAN))
        assertEquals(Locale.FRANCE,uiLocale("system",Locale.FRANCE))
        assertEquals(Locale.JAPAN,uiLocale("ja",Locale.CHINA))
    }

    @Test fun everySongAndFilterHasLocalizedText() {
        assertEquals(140,songs.size)
        assertEquals(36,songbook35.size)
        val labels = songs.flatMap { listOf(it.title,it.kind,it.region,it.level()) } +
            songs.filter { it.kind == "世界名曲" }.map { it.alias.substringBefore(" · ") }
        for (key in labels.distinct()) {
            val name = catalogNames[key]
            assertNotNull(key,name)
            assertFalse(key,name!!.english.isBlank() || name.japanese.isBlank() || name.traditional.isBlank())
            assertEquals(key,catalogName(key,Locale.CHINA))
        }
        for (locale in listOf(Locale.ENGLISH, Locale.CHINA, Locale.TAIWAN, Locale.JAPAN, Locale.KOREA, Locale.FRANCE, Locale.GERMANY, Locale.forLanguageTag("es"))) {
            assertEquals(songs.size, songs.map { catalogName(it.title,locale) }.distinct().size)
        }
    }

    @Test fun searchUsesAllLanguagesAndKeepsStableKeys() {
        val tracks = songs.map { Track(it,0,0,0,0,false) }
        val filter = CatalogFilter()
        for ((term, key) in listOf("캉딩" to "康定情歌", "Schwanensee" to "天鹅湖", "Para Elisa" to "致爱丽丝", "Frère Jacques" to "两只老虎", "frere jacques" to "两只老虎", "カノン" to "卡农",
            "兩隻老虎" to "两只老虎", "Fur Elise" to "致爱丽丝", "Mozart" to "土耳其进行曲",
            "ブラームス" to "勃拉姆斯摇篮曲", "茉莉花" to "茉莉花")) {
            filter.query = term
            assertTrue(term, tracks.any { filter.matches(it) && it.song.title == key })
        }
        filter.query = ""
        filter.tab = 5
        assertEquals(songbook35,tracks.filter(filter::matches).map { it.song })
        filter.kind = "世界名曲"
        assertTrue(tracks.filter(filter::matches).any { it.song.title=="月光奏鸣曲" })
    }
}
