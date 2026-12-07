package com.kreativekoala.elevatecareers

import com.kreativekoala.elevatecareers.data.OnboardingManager
import org.junit.Assert.assertEquals
import org.junit.Test

class StartDestinationTest {

    @Test
    fun newUserStartsOnSignIn() {
        assertEquals("sign_in", OnboardingManager.startDestination(onboardingComplete = false, guestMode = false))
    }

    @Test
    fun guestStartsOnJobList() {
        assertEquals("job_list", OnboardingManager.startDestination(onboardingComplete = false, guestMode = true))
    }

    @Test
    fun onboardedUserStartsOnJobList() {
        assertEquals("job_list", OnboardingManager.startDestination(onboardingComplete = true, guestMode = false))
    }
}
