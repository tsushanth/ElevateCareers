package com.kreativekoala.elevatecareers

import com.kreativekoala.elevatecareers.data.AutofillData
import com.kreativekoala.elevatecareers.ui.application.JobApplicationUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JobApplicationUiStateTest {
    @Test fun autofillFailureLeavesErrorNullAndMarksUnavailable() {
        val state = JobApplicationUiState()
            .withAutofillResult(Result.failure<AutofillData>(Exception("User not authenticated")))

        assertNull(state.error)
        assertTrue(state.autofillUnavailable)
        assertFalse(state.isLoading)
        assertNull(state.autofillData)
    }
}
