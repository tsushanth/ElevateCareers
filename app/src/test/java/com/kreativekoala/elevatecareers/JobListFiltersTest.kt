package com.kreativekoala.elevatecareers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class JobListFiltersTest {
    @Test fun clearFiltersLeavesRemoteOffWhenItWasOff() {
        // The old Clear filters toggled Remote, turning it ON when only a job type was active.
        val cleared = JobListUiState(isRemoteOnly = false, selectedEmploymentType = "full_time").withFiltersCleared()
        assertFalse(cleared.isRemoteOnly)
        assertNull(cleared.selectedEmploymentType)
    }

    @Test fun clearFiltersTurnsRemoteOffWhenItWasOn() {
        val cleared = JobListUiState(searchQuery = "kotlin", isRemoteOnly = true, selectedEmploymentType = "contract").withFiltersCleared()
        assertFalse(cleared.isRemoteOnly)
        assertNull(cleared.selectedEmploymentType)
        assertEquals("", cleared.searchQuery)
    }

    @Test fun clearFiltersKeepsNonFilterState() {
        val jobs = listOf(Job(id = "1", title = "Dev", companyName = "Acme", applyUrl = "https://example.com"))
        val cleared = JobListUiState(jobs = jobs, isPersonalized = true, isRemoteOnly = true).withFiltersCleared()
        assertEquals(jobs, cleared.jobs)
        assertEquals(true, cleared.isPersonalized)
    }
}
