# ADR-002: Manual dependency injection via AppContainer

- Status: Accepted
- Date: 2026-12-07

## Context
The app has ~4 screens, 3 repositories, one worker and one clock. `AGENTS.md` forbids Hilt and new libraries without approval.

## Decision
Use a single `AppContainer` created in `FridgeWiseApplication`. It lazily builds `AppDatabase`, repositories, `Clock`, `ReminderScheduler`. ViewModels get dependencies through `viewModelFactory { initializer { … } }`; the worker reads the container from `applicationContext`. Settings use `SharedPreferences` instead of adding DataStore.

## Consequences
- ➕ Zero extra libraries, no annotation processing for DI, easy for students to read.
- ➕ Tests construct ViewModels directly with fakes and a fixed `Clock`.
- ➖ Wiring is manual; would not scale to a large multi-module app (Hilt would be reconsidered then).
