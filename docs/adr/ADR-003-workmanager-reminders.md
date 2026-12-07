# ADR-003: WorkManager periodic job for expiry reminders

- Status: Accepted
- Date: 2026-12-07

## Context
US-4 needs one daily summary notification even when the app is closed, surviving reboots and Doze, without exact timing.

## Options
1. `AlarmManager` exact alarm – precise, but needs `SCHEDULE_EXACT_ALARM` and boot receiver; overkill.
2. **WorkManager periodic work** – batteries-friendly, persists across reboots, testable with `work-testing`.
3. Foreground service – wrong tool, user-visible, battery cost.

## Decision
Use `PeriodicWorkRequest` (24 h) with unique name `expiry-reminder` and `ExistingPeriodicWorkPolicy.KEEP`. Toggle off → `cancelUniqueWork`. Notification permission handled in the settings screen (Android 13+).

## Consequences
- ➕ No duplicates, survives reboot, worker logic unit-testable with `TestListenableWorkerBuilder`.
- ➖ Time of day is not exact (WorkManager decides within the window); acceptable for a daily summary.
- ➖ No initial delay: the first run happens soon after install (or after re-enabling reminders), then every ~24 h.
