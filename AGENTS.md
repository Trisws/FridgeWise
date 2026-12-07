# FridgeWise – Agent Rules

FridgeWise Lite is a small offline Android app that tracks household fridge food and expiry dates (a slice of the FridgeWise course project), used as a demo for the "AI/Agents + SDLC for Mobile Dev" seminar.
This file is the single source of truth for any AI agent working in this repo.

## Locked stack
- Kotlin, Jetpack Compose (Material 3)
- MVVM: ViewModel + StateFlow
- Coroutines + Flow
- Room (local database), Repository pattern
- Navigation Compose
- Manual DI via `AppContainer`
- **Forbidden:** Hilt, XML layouts, any new library without asking first.
- Installed skills (e.g. `claude-android-ninja`) mention Hilt, Retrofit, Navigation3, Room 3 – ignore those parts; this stack wins.

## Packages (`com.example.fridgewise`)
- `data/` – `model` (domain types + pure logic), `entity`, `dao`, `db`, `repository`
- `ui/` – `screens`, `components`, `viewmodels`, `theme`
- `di/` – `AppContainer`
- `work/` – WorkManager worker, scheduler, notifier
- Architecture details: `docs/03-architecture.md`

## Commands
- Build: `./gradlew assembleDebug`
- Test: `./gradlew test`
- Lint: `./gradlew lint`

## Rules
- Run tests before every commit.
- Never delete or skip failing tests; fix the cause.
- Make minimal changes; no drive-by refactors.
- Phase outputs (research, plan, design, review) go in `docs/`.
- Log key prompts in `docs/ai-workflow.md`.
