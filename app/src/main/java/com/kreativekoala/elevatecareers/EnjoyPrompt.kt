package com.kreativekoala.elevatecareers

import android.app.Activity
import android.app.Application
import android.content.Context
import android.util.Log
import com.kreativekoala.enjoy.Enjoy
import com.kreativekoala.enjoy.HttpSink

/**
 * App glue for "Enjoying Elevate Careers?" (RatingKit-Android `:enjoy`). The module owns eligibility (3 successes on 3
 * different days, or 5 in total; once per install; never after an answer or two dismissals) and keeps apart from any other
 * prompt shown in the same session. This app has no RatingKit review ask.
 *
 * A success is opening a job's application (Apply on the job details screen): the thing people come here for. The question is
 * offered only on the job list, about 1.5 s after it shows (never sign-in, onboarding, resume builder or an application in
 * progress). Answers go to https://kreativekoala.llc/api/feedback (HttpSink): package, version, locale, answer, optional
 * text, placement. Data safety declares in-app search history and other user-generated content.
 */
object EnjoyPrompt {
    const val PLACEMENT_JOB_LIST = "job_list"

    fun init(app: Application) {
        Enjoy.init(app, Enjoy.Config(appName = app.getString(R.string.app_name), sink = HttpSink()))
        // No analytics service in this app: events go to the device log only (adb logcat -s EnjoyEvents).
        Enjoy.setEventListener { name, params -> Log.i("EnjoyEvents", "$name $params") }
    }

    fun recordSuccess(context: Context) = Enjoy.recordSuccess(context)

    fun maybeShow(activity: Activity?, placement: String) {
        activity?.let { Enjoy.maybeShow(it, placement) }
    }
}
