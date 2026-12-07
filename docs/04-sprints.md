# 04 – Sprint Plan: FridgeWise Lite v1.0

> Phase 5 – Sprint planning. Team: 1 human (product owner / approver) + AI agents (lead, coder, tester, reviewer). Sprint = one working session; estimates in story points (1 pt ≈ 1 h agent + review).

## Sprint 1 – Data layer, dashboard, add food

**Goal:** a user can add food and see it on the dashboard with correct counters.

| Item | Issue | Branch | Pts | Definition of done |
|---|---|---|---|---|
| Data layer: entity, DAO, DB, repository, `ExpiryCalculator`, `AppContainer` | #1 | `feature/1-inventory-dashboard` | 3 | Pure-function tests for every expiry boundary |
| US-1 Inventory dashboard (counters, list, search, filters, swipe + undo) | #1 | `feature/1-inventory-dashboard` | 5 | VM tests with fake repo + fixed clock; AC 1.1–1.8 |
| US-2 Add food (form, validation, save) | #2 | `feature/2-add-food` | 3 | Validator + VM tests; AC 2.1–2.6 |

## Sprint 2 – Detail/edit/delete, expiry reminder

**Goal:** full item lifecycle and daily reminders.

| Item | Issue | Branch | Pts | Definition of done |
|---|---|---|---|---|
| US-3 Detail, edit (reuse form), delete with confirm | #3 | `feature/3-food-detail` | 3 | VM tests; AC 3.1–3.5 |
| US-4 Reminder worker, scheduler, notifier, settings + permission | #4 | `feature/4-expiry-reminder` | 5 | Worker logic tests; AC 4.1–4.6 |

## Sprint 3 – Recipe suggestions (only if time)

| Item | Issue | Branch | Pts | Definition of done |
|---|---|---|---|---|
| US-5 Seeded recipes + ranking | #5 | `feature/5-recipe-suggestions` | 3 | Ranking pure-function tests; AC 5.1–5.4 |

## Per-story workflow (Phase 6)

1. Branch `feature/<issue>-<name>` from `main`.
2. Implement (coder role) + unit tests (tester role): fake repository, `kotlinx-coroutines-test`, fixed `Clock`.
3. `./gradlew lint test assembleDebug` green locally.
4. Conventional commits referencing the issue, e.g. `feat(inventory): add dashboard counters (#1)`.
5. `gh pr create` (what / why / how tested / screenshots).
6. `sdlc-reviewer` agent reviews the diff → fixes → review summary posted as PR comment.
7. CI green → merge (squash off, merge commit) → issue closed by `Closes #n`.

## Phase 7 (after sprints)
Room DAO instrumented test, worker test, Compose UI test, manual QA checklist → `docs/05-testing.md`.
