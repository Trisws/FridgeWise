# AI Workflow Log

How the AI-agent tooling for FridgeWise was set up.

| Step | Tool/repo | What it controls | Files added |
|------|-----------|------------------|-------------|
| 1. Project skeleton | Android Studio-style template by hand (AGP 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00) | What the app builds on: Gradle, Compose M3, minSdk 26 | `app/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `gradlew`, `.gitignore`, `.gitattributes` |
| 2. Android skills | [android/skills](https://github.com/android/skills) via Android CLI (`android skills add --all`) | Official Android best practices the agent loads on demand (edge-to-edge, navigation, R8, etc.) | `.claude/skills/<42 android skills>` |
| 3. SDLC workflow | [krukovden/sdlc](https://github.com/krukovden/sdlc) (`npx github:krukovden/sdlc claude`) | Multi-agent process: clarify → research → plan → design → implement → review | `.sdlc/`, `.claude/agents/sdlc-*.md`, `.claude/commands/sdlc*.md`, `.claude/settings.json`, `.claude/CLAUDE.md`, `.claude/skills/sdlc` and other generic skills |
| 4. Compose UI skill | [Drjacky/claude-android-ninja](https://github.com/Drjacky/claude-android-ninja) (`npx skills add`) | Compose / Kotlin / architecture guidance (Hilt, Retrofit parts overridden by AGENTS.md) | `.claude/skills/claude-android-ninja/`, `skills-lock.json` |
| 5. Project rules | Hand-written | Locked stack, packages, commands, working rules for every agent | `AGENTS.md`, `CLAUDE.md`, `.sdlc/guidelines/conventions.md` (rewritten from Angular/C# to Android) |
| 6. CI | GitHub Actions | Lint + test + build on every push/PR to main; uploads debug APK | `.github/workflows/android-ci.yml` |

## Key prompts

Log important prompts here as the project evolves.

## FridgeWise Lite – phase log

| Phase | Agent / skill | Key prompt (summary) | Output | Human checkpoint |
|---|---|---|---|---|
| 0. Rename | Main agent | "Rename TaskMate → FridgeWise, verify build" | `com.example.fridgewise`, commit `chore: rename project to FridgeWise` | – |
| 1. Inception | Main agent (analyst role) | "Product brief: problem, users, goals, metrics, v1.0 vs out-of-scope from full proposal" | [00-product-brief.md](00-product-brief.md) | – |
| 2. Requirements | Main agent (analyst role) + `gh` | "User stories, Given/When/Then, MoSCoW; create backlog as GitHub Issues" | [01-requirements.md](01-requirements.md), issues #1–#5 with `story` + `priority:*` labels | – |
| 3. UX/UI | Main agent + `claude-android-ninja` (theming, accessibility quick refs) | "Screens, Mermaid flow, ASCII wireframes with 4 states, M3 design system, components with @Preview before screen logic" | [02-ux-ui.md](02-ux-ui.md), `ui/theme/*`, `ui/components/*` | ⏸ Design approval |

Notes:
- The SDLC package has no separate analyst/architect agents; those roles are done by the main agent (Lead role). `sdlc-coder`, `sdlc-tester` and `sdlc-reviewer` are used from Phase 6.
- `android preview render` (Android CLI) was tried for PNG previews but its first run was too slow (downloads the render engine); previews are reviewed in Android Studio instead.

### Phase 6 – implementation log

Model policy (decided by the human before US-2): routine plan-following work runs on **Sonnet**, risky or quality-gate work on **Opus**.

| Role | Agent | Model |
|---|---|---|
| Lead (orchestrate, verify builds, PRs, merge) | main session | Opus 5.5 |
| Coder | `sdlc-coder` | Sonnet (US-2, US-3, US-5) · Opus (US-1, US-4) |
| Tester | `sdlc-tester` | Sonnet (from US-2) · Opus (US-1) |
| Reviewer | `sdlc-reviewer` | Opus (always – quality gate, cross-model check of Sonnet's code) |

| Story | PR | Agents | Review outcome | Human checkpoint |
|---|---|---|---|---|
| US-1 Dashboard (#1) | [#6](https://github.com/Trisws/FridgeWise/pull/6) | coder → tester → reviewer → coder (fixes) → tester (tests) | CHANGES_REQUESTED: 3 major (undo snackbar never expired, no TalkBack delete, no add action) → fixed / deferred to #2 | Model-policy decision |
| US-2 Add food (#2) | [#7](https://github.com/Trisws/FridgeWise/pull/7) | coder (Sonnet) → tester (Sonnet) → reviewer (Opus) → coder/tester fixes (Sonnet) | CHANGES_REQUESTED: **blocker** – date field never opened the picker (clickable on a read-only TextField), so no item could be saved; Sonnet's own tests could not catch it → fixed with the M3 pointerInput pattern | – |
| US-3 Detail & edit (#3) | [#8](https://github.com/Trisws/FridgeWise/pull/8) | coder (Sonnet) → tester (Sonnet) → reviewer (Opus) → fixes (Sonnet) | CHANGES_REQUESTED: **major** – `launchSingleTop` on a route with arguments reused the entry (detail of A, edit of B) and unguarded `popBackStack` could blank the screen → `dropUnlessResumed` + pop only while resumed | – |
| US-4 Expiry reminder (#4) | [#9](https://github.com/Trisws/FridgeWise/pull/9) | coder (**Opus**) → tester (Sonnet) → reviewer (Opus) → fixes | CHANGES_REQUESTED: **2 major** – Android 13+ permission never requested on first run (reminders silently dropped); worker/scheduler untested → first-run request + `ReminderJob` extracted for JVM tests | – |

Lessons from US-1:
- CI had never passed since setup: `gradlew` was committed from Windows without the exec bit. Found only when the first PR ran CI → fixed with `git update-index --chmod=+x gradlew`.
- US-4: even code written by Opus had 2 major issues found by an Opus reviewer with a fresh context – review value comes from the separate role/context, not only from a different model.
- US-2: the cross-model review paid off – Opus caught a Sonnet UI blocker that all JVM tests missed. Lesson: UI behaviour needs Compose UI tests (Phase 7).
- Injecting `Dispatchers.Default` broke 19 tests until the tester passed the test dispatcher – a good example of why tests run on every change.

### Phase 7 – testing log

| Step | Agent / model | Key prompt (summary) | Output | Human checkpoint |
|---|---|---|---|---|
| Instrumented tests | `sdlc-tester` (Sonnet) | "Write instrumented tests only, no production changes: DAO on in-memory Room, WorkManager scheduler + worker with `work-testing`, prefs persistence, Compose UI 'add food → appears in dashboard, counters update'; run on the emulator; report a production bug instead of weakening a test" | 5 classes, 26 tests in `app/src/androidTest` (25 + 1 after review) | – |
| Verification | Lead (Opus) | Re-ran `lint test assembleDebug connectedDebugAndroidTest` itself instead of trusting the agent report | 120 unit + 26 instrumented, 0 failures | – |
| Manual QA checklist | Lead (Opus) | "Map every acceptance criterion to a manual check with a pass/fail column" | [05-testing.md](05-testing.md) §4, 34 rows | ⏸ Human runs the checklist |
| Manual QA run | Lead (Sonnet 5.5, session switched by the human) | "Do the QA yourself, leave only the parts that really need a human" – drove the emulator over adb (`tools/qa/ui.py`), read the notification and job state with `dumpsys`, measured dark-mode contrast from screenshots | 31 pass, 3 partial (Q4, Q32, Q34), 1 unconfirmed (Q7); screenshots in `docs/qa-screenshots/` | ⏸ Human decides Q7 (tap Hoàn tác by hand), Q4 (accented search) and Q32 (TalkBack) |

Lessons:
- The Compose UI test failed first with `NoSuchMethodError` – not an app bug but a dependency skew: the app APK carried kotlinx-coroutines 1.9.0 (transitive) while the test APK expected 1.11.0. JVM tests can't see this class of problem; only running on a device did. Fixed with a version constraint on the existing transitive artifact (no new library). The reviewer pointed out that a debug-only constraint would leave release on 1.9.0, untested, so it now applies to all variants.
- The UI test taps the read-only expiry field itself, so the US-2 blocker now has an automated regression test.
- Instrumented tests are not in CI (no emulator on the runner) – a conscious trade-off for v1.0, noted for the retrospective.
- A QA tool is only as good as its limits: adb could not type accents (Q4 partial) and its tap on the snackbar action did not register (Q7 unconfirmed). Those rows are marked as such instead of pass/fail, so nobody reads them as verified.
- Reading the screen beat copying the SQLite file: a `run-as` copy of the DB (with WAL) was stale and nearly produced a wrong bug report.
- The QA run found one product gap no automated test could: the Material 3 date picker is English on a non-Vietnamese device (NFR-2). Worth a Phase 9 candidate.
- An agent driving a shared emulator must check which app is in front before every input: a double Back left the app and the next taps landed in the user's other app.

## Phase 8 – Release v1.0.0

| Step | Agent / skill | Key prompt | Output | Human checkpoint |
|------|---------------|-----------|--------|------------------|
| Release prep | Lead (Sonnet 5.5) | "versionCode/versionName, CHANGELOG (Keep a Changelog), CI on tag push builds the APK and creates a GitHub Release" | `versionName` 1.0.0, `CHANGELOG.md`, `release` job in `android-ci.yml` | ⏸ Human approves before the `v1.0.0` tag is pushed |

Notes:
- The release job reuses the debug APK from the `build` job: there is no signing keystore and secrets must not live in source, so the asset is installable for a demo but not a Play Store build.
- Release notes are cut from the matching `CHANGELOG.md` section, so the changelog stays the single source.

## Phase 9 – Bug fix v1.0.1

| Step | Agent / skill | Key prompt | Output | Human checkpoint |
|------|---------------|-----------|--------|------------------|
| Bug report | Lead (Sonnet 5.5) | "Pick one realistic bug, do not invent one" – took Q34 from the manual QA | Issue #13 | Human chose Q34 over Q7 |
| Fix + regression test | Lead (Sonnet 5.5) | "Check and fix" | `ProvideVietnameseLocale`, explicit Vietnamese `DatePickerState`, `AddFoodFlowTest.datePicker_isVietnamese_whateverTheDeviceLanguage` | Human allowed emulator use |

Lessons:
- Several attempts failed before the cause was found, each fixing only part of it: (1) a Compose locale provider is ignored because the dialog window re-provides the device locale; (2) Material 3 reads `LocalResources`, not only `LocalContext`; (3) the calendar locale lives in `DatePickerState`, and `rememberDatePickerState` has no locale parameter, so the public `DatePickerState(locale, ...)` factory is needed. Logging the locale at each layer found it faster than reasoning.
- The regression test first failed on the old code for the right reason, then passed (27 instrumented tests, 120 unit tests, lint and assembleDebug all green).
- Review (Opus) caught that `remember` would lose the user's pick on rotation, and that two assertions of the first regression test could not fail (month name depends on today's date; weekday headers are narrow text): the state is now saved with a `listSaver`, and the test checks weekday content descriptions and every English month name instead, and skips itself on a Vietnamese device.

## Phase 10 – Retrospective and README

| Step | Agent / skill | Key prompt | Output | Human checkpoint |
|------|---------------|-----------|--------|------------------|
| Wrap-up | Lead (Sonnet 5.5) | "Retrospective: what worked, what went wrong, where agents helped; README with the SDLC phase table" | [06-retrospective.md](06-retrospective.md), `README.md` | Human reads the retrospective and the open items |


## Phase 11 – UI redesign (v1.1)

| Step | Agent / skill | Key prompt | Output | Human checkpoint |
|------|---------------|-----------|--------|------------------|
| UX research | Lead (Opus 5.5), web search | "Before redesigning, look at UI/UX references online first" | [07-redesign-research.md](07-redesign-research.md) (sources, problems in v1.0, decisions D1–D10) | ⏸ Human asked for research before any design |
| Mockups | Lead (Opus 5.5), Claude design canvas | "Mockups for Dashboard, Add food and Detail from the research" | Canvas with three artboards, implementation spec appended to the research note | ⏸ Human approved all of D1–D10 ("Duyệt, làm hết") |
| Implementation | `sdlc-coder` (Sonnet 5.5) | "Implement the spec in `docs/07-redesign-research.md`; grouping, quick expiry and stepper logic in the ViewModel with unit tests" | Theme tokens, Be Vietnam Pro font, new components, 4 new unit-test classes | – |
| Visual QA | Lead (Opus 5.5), emulator + `tools/qa/ui.py` | "Compare each screen with the mockup, light and dark" | `r-*.png` screenshots | Human allowed emulator use |
| Review | `sdlc-reviewer` (Opus 5.5) | "Review against the spec: correctness, accessibility, dark-mode contrast, test quality" | Review comment on the PR | – |

Lessons:
- Asking for references first changed the design: grouping by urgency and relative times came from comparable apps, not from the first instinct to restyle the existing tiles.
- Screenshots caught two bugs the tests could not: a truncated label ("Dùng hôm" on a narrow tile) and a dark-mode summary card whose green "fresh" bar segment matched the card colour.
- Restarting the emulator wiped the seeded data; seeding the Room file through `run-as` is quicker than typing items through the UI.
- Review (Opus) measured what screenshots could not: the selected summary count fell to 3.9:1 contrast (selection is now a 2 dp outline on the same fill), and the storage segments were 40 dp touch targets (now 48 dp). It also found that a chip can light up in edit mode when the saved date happens to equal today + N; that is kept on purpose, because the chip describes the date and a test covers it.

## Phase 12 – In-app assistant agent (research)

| Step | Agent / skill | Key prompt | Output | Human checkpoint |
|------|---------------|-----------|--------|------------------|
| Research + proposal | Lead (Opus 5.5), web search, installed skills (`litert-lm`, `ml-kit-genai-prompt-api`, `mlkit-agent-api`, `appfunctions`) | "Look online and propose ideas for an agent inside the app; check which skills are needed to build it, and how to stop it answering questions outside its scope" | [08-assistant-agent-research.md](08-assistant-agent-research.md) | ⏸ Human decides: offline vs online engine, devices, first-version jobs, guardrail skill |
| Model spike | Lead (Opus 5.5), LiteRT-LM CLI on the dev laptop | "Run both models"; then "app plus model must stay under 500 MB; look beyond Qwen" | [09-assistant-model-spike.md](09-assistant-model-spike.md), `tools/spike/assistant/` (cases, runner, raw results) | ⏸ Human set the 500 MB budget and the API fallback |
| Free API + Gemini smoke test | Lead (Opus 5.5), web search, `run_spike.py --quick` on the Gemini free tier | "I want it free"; "Try Gemini free"; "run fewer cases" | [08 free options](08-assistant-agent-research.md), [09 follow-up](09-assistant-model-spike.md) | ⏸ Human created the AI Studio key |
| Integration plan | Lead (Opus 5.5) | "Once confirmed it works, plan and propose how to integrate the agent into the app" | [10-assistant-plan.md](10-assistant-plan.md) | ⏸ Human approves libraries, INTERNET permission, scope |
| Build + review | Coder (Sonnet) → Reviewer (Opus, 2 cycles) → Lead fix | "Approve, build it" | `assistant/`, `AssistantScreen`, pre-filled add form, 225 unit tests | ⏸ Human approved Firebase libraries + INTERNET; Firebase project still to be created |
| Firebase setup + device test | Lead (Opus 5.5), built-in browser, adb/uiautomator | "Do it for me"; "whatever you can do, just do it, don't ask me" | Firebase on the existing Cloud project, Android app registered, `local.properties` (not committed), Gemini checked on the emulator | ⏸ Human signed in, accepted the Gemini API and Cloud terms, added the App Check debug token |
| Release | Lead (Opus 5.5) | "Do the rest instead of listing it" | PR #19 merged, v1.2.0 | ⏸ Human asked for the merge and release |
| Demo APK with Gemini | Lead (Opus 5.5) | "The demo runs on another machine, so the downloaded app must work right away" | `firebase_app_check_debug_token` resValue + CI secrets, v1.2.1 | ⏸ Human accepted the trade-off: the token in a public APK lets others use the free quota |

Lessons (Phase 12):
- Measuring beat reading model cards: Qwen3.5-0.8B looked best on paper (newest, fastest, tool calling) and was the worst router in practice.
- The first review fix over-corrected: making the "expired food is safe" check stricter to stop false alarms let real unsafe phrasings through, and a later self-check found that "đừng" and "dùng" become the same word once diacritics are stripped. Safety filters need must-reject and must-keep test lists together.
- Consoles block agents at terms and secrets: the agent could create projects and read IDs, but accepting terms, revealing some keys and registering tokens stayed with the human. Plan those clicks as human checkpoints.
- Free tiers limit the test, not the model: Flash hit HTTP 429 in one short run, so the spike ran a 27-case subset and Flash-Lite is the model to plan around.
- A first batch silently produced garbage after the server swapped models on the GPU; checking raw outputs, not only the summary, caught it. One model per server process fixed it.
