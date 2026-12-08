# Retrospective – FridgeWise Lite v1.0

An honest look back at building FridgeWise Lite with AI agents across a full SDLC. Releases: [v1.0.0](https://github.com/Trisws/TaskMate/releases/tag/v1.0.0), [v1.0.1](https://github.com/Trisws/TaskMate/releases/tag/v1.0.1).

## What shipped
- 4 of 5 stories (US-1 to US-4, the *must* stories). US-5 (recipe suggestions, *could*) was deliberately left for v1.1.
- 120 JVM unit tests, 27 instrumented tests, a 35-row manual QA checklist (31 pass, 3 partial, 1 unconfirmed at v1.0.0; Q34 fixed in v1.0.1).
- 14 pull requests, 2 releases, 1 real bug found by QA and fixed with a regression test.

## What worked
- **Docs before code.** The brief, requirements, UX and ADRs gave the coders a plan to follow. Most Sonnet-written code needed little rework because the plan was concrete.
- **Cross-model review.** Opus reviewing Sonnet's code caught real defects every time: a US-2 blocker (the date field could not be tapped), input-parsing gaps, unsafe navigation, a missing first-run permission request, and, in the last PR, a state that lost the user's pick on rotation and two assertions that could never fail.
- **Verify, do not trust.** Re-running the build and tests ourselves instead of accepting "it passes" found the coroutines version skew that broke every instrumented test (a `NoSuchMethodError` caused by a transitive dependency, not by the app).
- **Human checkpoints at the right places.** Design approval, release tags and the choice of bug were the human's calls; everything between was agent work.

## What went wrong
- **The date picker took far too many attempts.** Four partial fixes (a locale provider that a dialog window ignores, `LocalContext` vs `LocalResources`, the global default locale, and finally the calendar locale living in `DatePickerState`) before logging the locale at each layer revealed the cause. Reading the library's bytecode and logging would have saved most of that time.
- **Q7 (Undo after delete) is still unconfirmed.** adb could not tap the snackbar action reliably, so a human has to try it once. This is the weakest point of the QA.
- **A double Back on the shared emulator left the app** and the next taps landed in the user's other app. No data was changed, but the lesson stands: check which app is in front before every input.
- **Instrumented tests are not in CI** (no emulator on the runner), so regressions there are only caught when someone runs them.
- **The release APK is debug-signed.** No keystore and no secrets in source, so it is fine for a demo but not for Play Store.
- **Context did not survive a long session.** Summaries lost details more than once; durable facts belong in `docs/`, not in the chat.

## Where the agents helped most and least
| Helped most | Helped least |
|---|---|
| Boilerplate and plan-following code (Room, repository, ViewModels, Compose screens) | Debugging library behaviour without evidence (the date picker) |
| Writing tests for edge cases the coder missed | Judging how a screen *looks* (a human glance is still needed for Q28 and Q31) |
| Reviewing a diff against the rules in AGENTS.md | Anything needing a real device skill: TalkBack, accented input |
| Release plumbing: changelog, tag-triggered CI job | |

## Follow-ups (not in v1.0)
- Confirm Q7 by hand; file a bug if the item does not come back.
- Q4 (accented search with a real keyboard) and Q32 (TalkBack) by a human.
- US-5 recipe suggestions (v1.1).
- Run instrumented tests in CI with an emulator action, and sign release builds with a keystore held in GitHub Secrets.
- Fix the stack description in `.claude/CLAUDE.md` (it still lists Angular and C#, which this project does not use).
- Rename the GitHub repository from `TaskMate` to `FridgeWise`.
