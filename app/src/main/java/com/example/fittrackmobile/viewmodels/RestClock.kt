package com.example.fittrackmobile.viewmodels

/** All timestamps use SystemClock.elapsedRealtime, including time spent asleep. */
data class RestClock(val millis: Long, val started: Long? = null) {
    fun remaining(now: Long) = (millis - (now - (started ?: now))).coerceAtLeast(0L)
    fun seconds(now: Long) = (remaining(now) + 999) / 1000
    fun toggle(now: Long): RestClock =
        if (started == null) copy(started = now) else RestClock(remaining(now))
}
