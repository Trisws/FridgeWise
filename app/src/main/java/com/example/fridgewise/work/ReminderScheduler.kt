package com.example.fridgewise.work

/** Keeps the periodic reminder job in line with the user's setting (AC 4.1, 4.4). */
fun interface ReminderScheduler {
    fun sync(enabled: Boolean)
}
