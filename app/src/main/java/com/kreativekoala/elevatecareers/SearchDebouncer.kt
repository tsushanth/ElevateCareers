package com.kreativekoala.elevatecareers

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job as CoroutineJob

/**
 * Runs [onSearch] once the query has stopped changing for [delayMillis].
 * A new [submit] cancels the pending one, so quick typing causes a single search.
 */
class SearchDebouncer(
    private val scope: CoroutineScope,
    private val delayMillis: Long = 400L,
    private val onSearch: (String) -> Unit
) {
    private var pending: CoroutineJob? = null

    fun submit(query: String) {
        pending?.cancel()
        pending = scope.launch {
            delay(delayMillis)
            onSearch(query)
        }
    }

    fun submitNow(query: String) {
        pending?.cancel()
        pending = null
        onSearch(query)
    }
}
