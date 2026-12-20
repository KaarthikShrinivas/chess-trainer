package com.chesstrainer.app.data

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class JobJournalTest {

    private val file = Files.createTempDirectory("jobs").resolve("jobs.txt").toFile()

    @Test
    fun keepsUnfinishedJobsInOrderWithoutDuplicates() {
        val journal = JobJournal(file)
        journal.add("a")
        journal.add("b")
        journal.add("a")
        assertEquals(listOf("a", "b"), JobJournal(file).entries())
        journal.remove("a")
        journal.remove("missing")
        assertEquals(listOf("b"), JobJournal(file).entries())
    }

    @Test
    fun missingFileMeansNoJobs() {
        assertEquals(emptyList(), JobJournal(file).entries())
    }
}
