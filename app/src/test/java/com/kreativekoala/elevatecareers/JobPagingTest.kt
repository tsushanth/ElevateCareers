package com.kreativekoala.elevatecareers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobPagingTest {
    private fun job(id: String) = Job(id = id, title = "T$id", companyName = "Acme", applyUrl = "https://example.com/$id")

    @Test fun fullPageMeansMoreShortPageStops() {
        assertTrue(JobPaging.hasMore(JobPaging.PAGE_SIZE))
        assertFalse(JobPaging.hasMore(JobPaging.PAGE_SIZE - 1))
        assertFalse(JobPaging.hasMore(0))
    }

    @Test fun appendKeepsOrderAndSkipsRepeatedIds() {
        val merged = JobPaging.append(listOf(job("1"), job("2")), listOf(job("2"), job("3"), job("3"), job("1"), job("4")))
        assertEquals(listOf("1", "2", "3", "4"), merged.map { it.id })
    }

    @Test fun appendToEmptyDeduplicatesFirstPage() {
        assertEquals(listOf("a", "b"), JobPaging.append(emptyList(), listOf(job("a"), job("b"), job("a"))).map { it.id })
    }
}
