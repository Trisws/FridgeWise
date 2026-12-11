# FridgeWise Lite

A small, offline Android app that tracks the food in your fridge and tells you before it expires. UI in Vietnamese. Built as the demo for the seminar "AI/Agents + SDLC for Mobile Dev": every phase of a real mobile SDLC was driven by AI agents with human checkpoints.

**Latest release:** [v1.2.0](https://github.com/Trisws/FridgeWise/releases/tag/v1.2.0) (APK attached; debug-signed, for demo use).

## Relation to the full FridgeWise proposal
FridgeWise Lite is one slice of the larger FridgeWise course project (household food tracking, shopping and recipe ideas). Lite covers only inventory and expiry reminders, fully offline, with no account and no network. Recipe suggestions (US-5) are planned for v1.1. Scope and cuts are explained in [docs/00-product-brief.md](docs/00-product-brief.md).

## Features (v1.0)
- Dashboard with Fresh / Expiring soon / Expired counters, status filters and accent-insensitive search
- Add, view, edit and delete food items (swipe to delete with undo)
- Daily expiry reminder notification with a settings toggle
- Dark mode, no INTERNET permission, data stays on the device (Room)

## Screenshots
Redesigned UI, captured on an Android 17 (API 37) emulator, in [docs/qa-screenshots/](docs/qa-screenshots/) (the v1.0 screens are the `q*.png` files there):

| Dashboard | Add food | Detail | Dark mode |
|---|---|---|---|
| ![](docs/qa-screenshots/r-dashboard.png) | ![](docs/qa-screenshots/r-form.png) | ![](docs/qa-screenshots/r-detail.png) | ![](docs/qa-screenshots/r-dashboard-dark.png) |

## Build and run
Requirements: JDK 17, Android SDK (compileSdk 37.1), an emulator or device with Android 8.0+ (minSdk 26).

```
./gradlew assembleDebug        # build
./gradlew test                 # JVM unit tests (160)
./gradlew lint                 # lint
./gradlew connectedDebugAndroidTest   # instrumented tests (27), needs a device
```

Stack: Kotlin, Jetpack Compose (Material 3), MVVM with StateFlow, Coroutines and Flow, Room, Navigation Compose, WorkManager, manual DI (`AppContainer`). No Hilt, no XML layouts. Details in [docs/03-architecture.md](docs/03-architecture.md) and [docs/adr/](docs/adr/).

## How it was built: SDLC phase, agents, artifacts, human checkpoints
| SDLC phase | Agent / skill used | Artifact | Human checkpoint |
|---|---|---|---|
| 1. Inception | Lead agent (analyst role) | [Product brief](docs/00-product-brief.md) | – |
| 2. Requirements | Lead agent + `gh` | [User stories](docs/01-requirements.md), issues [#1–#5](https://github.com/Trisws/FridgeWise/issues) | – |
| 3. UX/UI | Lead agent + `claude-android-ninja` (theming, accessibility) | [UX/UI design](docs/02-ux-ui.md), `ui/theme`, `ui/components` | ⏸ Design approved by the human |
| 4. Architecture | Lead agent | [Architecture](docs/03-architecture.md), [ADRs](docs/adr/) | – |
| 5. Planning | Lead agent | [Sprint plan](docs/04-sprints.md) | – |
| 6. Implementation | `sdlc-coder`, `sdlc-tester` (Sonnet/Opus), `sdlc-reviewer` (Opus) | PRs [#6](https://github.com/Trisws/FridgeWise/pull/6), [#7](https://github.com/Trisws/FridgeWise/pull/7), [#8](https://github.com/Trisws/FridgeWise/pull/8), [#9](https://github.com/Trisws/FridgeWise/pull/9) with review comments | Model policy chosen by the human |
| 7. Testing | `sdlc-tester`, Lead agent (adb QA) | [Testing and QA](docs/05-testing.md), PRs [#10](https://github.com/Trisws/FridgeWise/pull/10), [#11](https://github.com/Trisws/FridgeWise/pull/11) | ⏸ Q7, Q4, Q32 left to the human |
| 8. Release | Lead agent, `devops-github` conventions | [CHANGELOG](CHANGELOG.md), tag-triggered CI release job, PR [#12](https://github.com/Trisws/FridgeWise/pull/12), [v1.0.0](https://github.com/Trisws/FridgeWise/releases/tag/v1.0.0) | ⏸ Human approved the `v1.0.0` tag |
| 9. Maintenance | Lead agent, `sdlc-reviewer` (Opus) | Bug [#13](https://github.com/Trisws/FridgeWise/issues/13), fix PR [#14](https://github.com/Trisws/FridgeWise/pull/14), [v1.1.0](https://github.com/Trisws/FridgeWise/releases/tag/v1.1.0) | ⏸ Human chose the bug and approved the `v1.0.1` tag |
| 10. Retrospective | Lead agent | [Retrospective](docs/06-retrospective.md) | – |
| 11. Redesign | Lead agent (UX research, mockups), `sdlc-coder` (Sonnet), `sdlc-reviewer` (Opus) | [Redesign research and spec](docs/07-redesign-research.md), mockup canvas, PR [#17](https://github.com/Trisws/FridgeWise/pull/17), [v1.1.0](https://github.com/Trisws/FridgeWise/releases/tag/v1.1.0) | ⏸ Human asked for research first, then approved D1–D10 and the `v1.1.0` tag |
| 12. In-app AI assistant | Lead agent (research, model spike, Firebase setup), `sdlc-coder` (Sonnet), `sdlc-reviewer` (Opus) | [Agent research](docs/08-assistant-agent-research.md), [model spike](docs/09-assistant-model-spike.md), [plan](docs/10-assistant-plan.md), PR [#19](https://github.com/Trisws/FridgeWise/pull/19), [v1.2.0](https://github.com/Trisws/FridgeWise/releases/tag/v1.2.0) | ⏸ Human chose the free Gemini option, approved the plan and the `v1.2.0` tag |

The full log of prompts, agents and lessons per phase is in [docs/ai-workflow.md](docs/ai-workflow.md). Rules for any agent working here are in [AGENTS.md](AGENTS.md).

## Known limitations
- Q7 (Undo after delete) was not confirmed on a device; accented search and TalkBack were not tested by a human (see [docs/05-testing.md](docs/05-testing.md)).
- Instrumented tests do not run in CI (no emulator on the runner).
