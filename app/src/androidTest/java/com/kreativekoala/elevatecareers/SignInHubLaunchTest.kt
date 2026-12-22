package com.kreativekoala.elevatecareers

import android.app.Activity
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Crash on 3.0.5 (watcher fingerprint 98e46c6e): Google's SignInHubActivity started without its "config" extra (a
 * restored or replayed launch) threw a NullPointerException in onCreate with play-services-auth 20.7.0. From 21.x it logs
 * and finishes instead. Each case below crashes the app's process on 20.7.0.
 */
@RunWith(AndroidJUnit4::class)
class SignInHubLaunchTest {
    private val hub = "com.google.android.gms.auth.api.signin.internal.SignInHubActivity"

    private fun launchFinishesQuietly(intent: Intent) {
        ActivityScenario.launch<Activity>(intent).use { scenario ->
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            assertEquals(Lifecycle.State.DESTROYED, scenario.state)
        }
    }

    private fun hubIntent(action: String?): Intent {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        return Intent(action).setClassName(ctx, hub)
    }

    @Test
    fun signInActionWithoutConfigFinishes() = launchFinishesQuietly(hubIntent("com.google.android.gms.auth.GOOGLE_SIGN_IN"))

    @Test
    fun noActionFinishes() = launchFinishesQuietly(hubIntent(null))
}
