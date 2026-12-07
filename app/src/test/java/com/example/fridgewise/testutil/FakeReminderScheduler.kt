package com.example.fridgewise.testutil

import com.example.fridgewise.work.ReminderScheduler

/** Records every [sync] call in order. */
class FakeReminderScheduler : ReminderScheduler {
    val syncCalls = mutableListOf<Boolean>()
    override fun sync(enabled: Boolean) {
        syncCalls += enabled
    }
}
