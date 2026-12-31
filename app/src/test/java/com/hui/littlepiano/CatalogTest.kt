package com.hui.littlepiano

import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    private fun track(title: String) = Track(songs.first { it.title == title },0,0,0,0,false)

    @Test fun newCatalogIsCategorized() {
        assertTrue(songs.size >= 72)
        assertTrue(songs.count { it.kind == "世界名曲" } >= 15)
        assertEquals(setOf("入门","基础","进阶"), songs.map { it.level() }.toSet())
        assertTrue(songs.all { it.region.isNotBlank() && it.kind.isNotBlank() })
    }

    @Test fun combineAllThreeFiltersWithFavoritesAndSearch() {
        val canon = track("卡农")
        val filter = CatalogFilter().apply {
            tab = 1
            query = "canon"
            level = "入门"
            region = "德国"
            kind = "世界名曲"
        }
        assertFalse(filter.matches(canon))
        canon.favorite = true
        assertTrue(filter.matches(canon))
        filter.query = "帕赫贝尔"
        assertTrue(filter.matches(canon))
        filter.level = "进阶"
        assertFalse(filter.matches(canon))
        filter.level = ""
        filter.region = "中国"
        assertFalse(filter.matches(canon))
        filter.region = ""
        filter.kind = "游戏童谣"
        assertFalse(filter.matches(canon))
    }

    @Test fun studyRecordsExcludeGameOnlyAndPreserveRehearsals() {
        val game = track("两只老虎").copy(best = 400)
        val favorite = track("小星星").copy(favorite = true)
        val first = track("找朋友").copy(at = 4)
        val replay = track("卡农").copy(at = 3, rounds = 2, lastPractice = 123)
        val done = track("清晨").copy(rounds = 1)
        val tracks = listOf(game,favorite,first,replay,done)
        assertEquals(listOf(replay,first,done),studyList(tracks,0))
        assertEquals(listOf(replay,first),studyList(tracks,1))
        assertEquals(listOf(replay,done),studyList(tracks,2))
    }
}
