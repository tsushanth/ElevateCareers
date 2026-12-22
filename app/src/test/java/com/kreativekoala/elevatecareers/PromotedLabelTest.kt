package com.kreativekoala.elevatecareers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromotedLabelTest {
    private fun job(promoted: Boolean = false) =
        Job(id = "1", title = "Engineer", companyName = "Acme", applyUrl = "https://example.com", promoted = promoted)

    @Test fun nonPromotedJobHidesPromotedLabel() {
        assertFalse(job(promoted = false).showsPromotedLabel())
    }

    @Test fun defaultJobHidesPromotedLabel() {
        assertFalse(Job(id = "1", title = "t", companyName = "c", applyUrl = "u").showsPromotedLabel())
    }

    @Test fun promotedJobShowsPromotedLabel() {
        assertTrue(job(promoted = true).showsPromotedLabel())
    }
}
