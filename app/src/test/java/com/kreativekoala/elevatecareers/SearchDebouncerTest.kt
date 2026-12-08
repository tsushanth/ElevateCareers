package com.kreativekoala.elevatecareers

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchDebouncerTest {

    @Test
    fun quickTypingTriggersOneSearchWithFinalKeyword() = runBlocking {
        val calls = mutableListOf<String>()
        val debouncer = SearchDebouncer(this, delayMillis = 50) { calls += it }

        debouncer.submit("k")
        debouncer.submit("ko")
        debouncer.submit("kotlin")
        assertEquals(emptyList<String>(), calls)

        delay(200)
        assertEquals(listOf("kotlin"), calls)
    }

    @Test
    fun submitNowSearchesImmediatelyAndCancelsPending() = runBlocking {
        val calls = mutableListOf<String>()
        val debouncer = SearchDebouncer(this, delayMillis = 50) { calls += it }

        debouncer.submit("andr")
        debouncer.submitNow("android")
        assertEquals(listOf("android"), calls)

        delay(200)
        assertEquals(listOf("android"), calls)
    }
}
