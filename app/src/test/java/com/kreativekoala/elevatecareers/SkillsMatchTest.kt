package com.kreativekoala.elevatecareers

import com.kreativekoala.elevatecareers.data.JobPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkillsMatchTest {
    private fun job(skills: List<String>) =
        Job(id = "1", title = "Dev", companyName = "Acme", applyUrl = "https://example.com/1", skills = skills)

    private fun prefs(skills: List<String>) = JobPreferences(
        desiredRoles = emptyList(), desiredLocations = emptyList(), remotePreference = null,
        desiredEmploymentTypes = emptyList(), desiredSalaryMin = null, desiredSalaryMax = null, skills = skills
    )

    @Test fun countsJobSkillsCaseInsensitively() {
        val match = skillsMatch(job(listOf("Kotlin", "SQL", "Docker", "AWS", "Go")), prefs(listOf("kotlin", " sql ", "AWS", "Rust")))
        assertEquals(3 to 5, match)
    }

    @Test fun duplicateJobSkillsCountOnce() {
        assertEquals(1 to 2, skillsMatch(job(listOf("Kotlin", "kotlin", "Java")), prefs(listOf("KOTLIN"))))
    }

    @Test fun guestOrEmptyUserSkillsGiveNull() {
        assertNull(skillsMatch(job(listOf("Kotlin")), null))
        assertNull(skillsMatch(job(listOf("Kotlin")), prefs(emptyList())))
    }

    @Test fun jobWithoutSkillsGivesNull() {
        assertNull(skillsMatch(job(emptyList()), prefs(listOf("Kotlin"))))
    }

    @Test fun noOverlapGivesNull() {
        assertNull(skillsMatch(job(listOf("Go")), prefs(listOf("Kotlin"))))
    }
}
