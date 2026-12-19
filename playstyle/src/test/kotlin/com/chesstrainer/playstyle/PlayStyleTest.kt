package com.chesstrainer.playstyle

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.position.Position
import com.chesstrainer.review.OpeningBook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayStyleTest {

    private val book = OpeningBook.loadBundled()

    private fun play(sans: String): Game = sans.split(" ").fold(Game.new()) { g, s -> g.playSan(s)!! }

    private val scholarsMate = play("e4 e5 Bc4 Nc6 Qh5 Nf6 Qxf7#")
    private val foolsMate = play("f3 e5 g4 Qh4#")

    @Test
    fun needsEnoughGames() {
        assertNull(PlayStyleAnalyzer.analyze(List(9) { GameSample(scholarsMate, Color.WHITE, null) }, book))
    }

    @Test
    fun quickAttackingWinsLookAggressiveAndSolid() {
        val report = assertNotNull(
            PlayStyleAnalyzer.analyze(List(10) { GameSample(scholarsMate, Color.WHITE, null) }, book),
        )
        val traits = report.traits.associate { it.kind to it.score }
        assertTrue(traits.getValue(TraitKind.AGGRESSION)!! >= 55)
        assertEquals(100, traits[TraitKind.SOLIDITY])
        assertNull(traits[TraitKind.TACTICS]) // needs reviewed games
        assertEquals(10, report.metrics.wins)
        assertEquals("e4", report.metrics.favouriteFirstMove)
        assertTrue(report.metrics.openingsAsWhite.isNotEmpty())
    }

    @Test
    fun quickLossesShowAsWeakness() {
        val samples = List(10) { GameSample(foolsMate, Color.WHITE, null) }
        val report = assertNotNull(PlayStyleAnalyzer.analyze(samples, book))
        assertEquals(0, report.traits.first { it.kind == TraitKind.SOLIDITY }.score)
        assertTrue(report.weaknesses.any { "losses end within" in it })
        assertTrue(report.tips.isNotEmpty())
    }

    @Test
    fun factsCountUserMovesOnly() {
        val facts = GameFactsExtractor.extract(GameSample(scholarsMate, Color.WHITE, null), book)
        assertEquals(4, facts.userMoves)
        assertEquals(1, facts.captures)
        assertEquals(1, facts.checks)
        assertTrue(facts.earlyQueenMove)
        val asBlack = GameFactsExtractor.extract(GameSample(scholarsMate, Color.BLACK, null), book)
        assertEquals(Outcome.LOSS, asBlack.outcome)
        assertEquals(3, asBlack.userMoves)
    }

    @Test
    fun phasesFollowMoveCountAndMaterial() {
        assertEquals(GamePhase.OPENING, GamePhase.of(Position.START, 0))
        assertEquals(GamePhase.MIDDLEGAME, GamePhase.of(Position.START, 30))
        assertEquals(GamePhase.ENDGAME, GamePhase.of(Position.fromFen("4k3/8/8/8/8/8/4P3/R3K3 w - - 0 1"), 5))
    }

    @Test
    fun evenTraitsMakeAnAllRounder() {
        val traits = listOf(
            TraitScore(TraitKind.AGGRESSION, 50),
            TraitScore(TraitKind.SOLIDITY, 55),
            TraitScore(TraitKind.TACTICS, null),
        )
        assertEquals(Archetype.ALL_ROUNDER, PlayStyleAnalyzer.archetypeOf(traits))
    }
}
