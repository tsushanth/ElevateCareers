package com.kreativekoala.elevatecareers.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

/**
 * Manages onboarding completion state
 *
 * Tracks whether the user has completed onboarding, separate from auth state.
 * This prevents showing onboarding every time the app opens.
 */
object OnboardingManager {

    private const val PREFS_NAME = "onboarding_prefs"
    private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
    private const val KEY_GUEST_MODE = "guest_mode"

    /**
     * Check if user has completed onboarding
     */
    fun isOnboardingComplete(context: Context): Boolean {
        val prefs = getPrefs(context)
        val isComplete = prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false)
        Log.d("OnboardingManager", "Onboarding complete: $isComplete")
        return isComplete
    }

    /**
     * Mark onboarding as complete
     * Call this when user finishes or skips onboarding
     */
    fun markOnboardingComplete(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETE, true).apply()
        Log.d("OnboardingManager", "✅ Onboarding marked as complete")
    }

    /**
     * Reset onboarding state
     * Call this when user signs out
     */
    fun resetOnboarding(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_COMPLETE, false)
            .putBoolean(KEY_GUEST_MODE, false)
            .apply()
        Log.d("OnboardingManager", "🔄 Onboarding reset")
    }

    /**
     * Whether the user chose to continue without signing in
     */
    fun hasChosenGuestMode(context: Context): Boolean =
        getPrefs(context).getBoolean(KEY_GUEST_MODE, false)

    /**
     * Remember that the user chose to continue without signing in
     */
    fun markGuestMode(context: Context) {
        getPrefs(context).edit().putBoolean(KEY_GUEST_MODE, true).apply()
    }

    /**
     * Clear guest mode, e.g. after a successful sign-in or sign-up
     */
    fun clearGuestMode(context: Context) {
        getPrefs(context).edit().putBoolean(KEY_GUEST_MODE, false).apply()
    }

    /**
     * Start destination for app launch: job list for onboarded users and guests
     */
    fun startDestination(onboardingComplete: Boolean, guestMode: Boolean): String =
        if (onboardingComplete || guestMode) "job_list" else "sign_in"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
}