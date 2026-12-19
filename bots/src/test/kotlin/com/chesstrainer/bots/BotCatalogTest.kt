package com.chesstrainer.bots

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BotCatalogTest {

    @Test
    fun botsHaveUniqueIdsAndRisingRatings() {
        val bots = BotCatalog.all
        assertEquals(bots.size, bots.map { it.id }.toSet().size)
        assertEquals(bots.map { it.rating }.sorted(), bots.map { it.rating })
    }

    @Test
    fun strengthGrowsWithRating() {
        val strengths = BotCatalog.all.map { it.strength }
        strengths.zipWithNext().forEach { (weaker, stronger) ->
            assertTrue(stronger.depth >= weaker.depth)
            assertTrue(stronger.randomMoveChance <= weaker.randomMoveChance)
        }
    }

    @Test
    fun everyTierHasABot() {
        assertEquals(BotTier.entries.toSet(), BotCatalog.all.map { it.tier }.toSet())
    }
}
