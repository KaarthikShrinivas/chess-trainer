package com.chesstrainer.lessons

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LessonCatalogTest {

    @Test
    fun everyLevelHasLessonsAndEveryLessonLoads() {
        LessonLevel.entries.forEach { level ->
            assertTrue(
                LessonCatalog.byLevel(level).isNotEmpty(),
                "$level has no lessons",
            )
        }
        assertEquals(LessonCatalog.all.size, LessonCatalog.all.map { it.id }.toSet().size)
    }

    @Test
    fun everySolutionPlaysThroughToTheEnd() {
        LessonCatalog.all.flatMap { it.steps }.filterIsInstance<LessonStep.FindMove>().forEach { step ->
            var progress = FindMoveProgress(step)
            while (!progress.isComplete) {
                progress = if (progress.replyDue) {
                    progress.playReply()
                } else {
                    assertNotNull(
                        progress.submit(assertNotNull(progress.expectedMove)),
                    )
                }
            }
        }
    }

    @Test
    fun playOutsStartWithTheUserToMoveAndAGame() {
        LessonCatalog.all.flatMap { it.steps }.filterIsInstance<LessonStep.PlayOut>().forEach { step ->
            assertTrue(step.start.legalMoves().isNotEmpty(), "No legal moves in ${step.start.toFen()}")
            assertTrue(step.goal.maxUserMoves > 0)
        }
    }

    @Test
    fun findsLessonsById() {
        assertEquals("Forks", LessonCatalog.byId("forks")?.title)
        assertEquals(null, LessonCatalog.byId("missing"))
    }
}
