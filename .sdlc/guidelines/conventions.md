# Coding Conventions

See the root `AGENTS.md` for the locked stack, package layout, commands and rules. Summary:

## Tech Stack

- **App:** Android, Kotlin, Jetpack Compose (Material 3)
- **Architecture:** MVVM (ViewModel + StateFlow), Repository, Room, Navigation Compose
- **Async:** Coroutines + Flow
- **DI:** manual via `AppContainer` (no Hilt)
- **Build/CI:** Gradle (Kotlin DSL, version catalog), GitHub Actions

## File Conventions

- Package root `com.example.taskmate`: `data/` (entity, dao, db, repository), `ui/` (screens, components, viewmodels, theme), `di/`.
- No XML layouts; no new libraries without asking.
