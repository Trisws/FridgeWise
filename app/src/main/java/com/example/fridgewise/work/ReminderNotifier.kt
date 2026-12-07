package com.example.fridgewise.work

/** Posts the daily expiry reminder. */
fun interface ReminderNotifier {
    fun notify(content: ReminderContent)
}
