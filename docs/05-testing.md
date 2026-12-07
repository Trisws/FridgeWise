# 05 – Testing: FridgeWise Lite v1.0

> Phase 7 – Testing. Inputs: [01-requirements.md](01-requirements.md) (acceptance criteria), [03-architecture.md](03-architecture.md).
> Owners: `sdlc-tester` agent (Sonnet) wrote the automated tests, `sdlc-reviewer` (Opus) reviewed them, and the human runs the manual QA checklist (§4).

## 1. Strategy (test pyramid)

| Level | Where | Runs on | What it covers |
|---|---|---|---|
| Unit (JVM) | `app/src/test` | `./gradlew test` (local + CI) | Pure domain logic (`ExpiryCalculator`, `TextNormalizer`, formatters, form validation, `ReminderPlanner`), every ViewModel with a fake repository, `kotlinx-coroutines-test` and a fixed `Clock`, and `ReminderJob` |
| Instrumented | `app/src/androidTest` | `./gradlew connectedDebugAndroidTest` (emulator/device, local only) | Room DAO on an in-memory DB, WorkManager scheduling + worker (`work-testing`), SharedPreferences persistence, Compose UI flow |
| Manual QA | §4 below | Human on emulator/device | Things automation cannot see well: system permission dialog, notification look, tapping a notification, dark theme, TalkBack |

Rules: never delete or skip a failing test; fix the cause (AGENTS.md). Time comes from an injectable `Clock`, so unit and worker date tests are deterministic. Exception: `AddFoodFlowTest` drives the real app, which uses the system clock, so it picks dates relative to the device's today.

CI (`.github/workflows/android-ci.yml`) runs `lint test assembleDebug` only. Instrumented tests need an emulator, so they run locally before a release. That trade-off is noted in the retrospective.

## 2. Automated test inventory

### Unit tests (JVM)

| Class | Tests | Covers AC |
|---|---|---|
| `ExpiryCalculatorTest` | 14 | §1 definitions, 1.1 |
| `TextNormalizerTest` | 7 | 1.4 (accent-insensitive search) |
| `FormattersTest` | 7 | 1.2, 2.6 (display) |
| `DashboardViewModelTest` | 24 | 1.1–1.8 |
| `FoodFormValidatorTest` | 14 | 2.2–2.4, 2.6 |
| `FoodFormViewModelTest` | 20 | 2.1–2.6, 3.2–3.3 |
| `FoodDetailViewModelTest` | 12 | 3.1, 3.4, 3.5 |
| `ReminderPlannerTest` | 8 | 4.2, 4.3 |
| `ReminderJobTest` | 5 | 4.2, 4.3 |
| `SettingsViewModelTest` | 9 | 4.4, 4.5 |
| **Total** | **120** | |

### Instrumented tests

| Class | Tests | Covers AC |
|---|---|---|
| `FoodItemDaoTest` (in-memory Room) | 10 | 1.2 (order by expiry, then name), 1.6 (restore keeps id), 2.5, 3.3, 3.5 (`observeById` → null after delete), `LocalDate` converter round-trip |
| `SharedPreferencesSettingsRepositoryTest` | 4 | 4.4 (setting persists across instances), 4.5 (permission-asked flag persists) |
| `WorkManagerReminderSchedulerTest` (`work-testing`) | 5 | 4.1 (one unique periodic work, 24 h period; enabling twice keeps the same id and generation 0, i.e. KEEP – not REPLACE or UPDATE), 4.4 (disable cancels, re-enable enqueues again) |
| `ExpiryReminderWorkerTest` (`TestListenableWorkerBuilder`, production `FridgeWiseWorkerFactory`) | 5 | 4.2 (one notification with only TODAY/SOON items), 4.3 (none when nothing due), retry → failure |
| `AddFoodFlowTest` (Compose UI, real `MainActivity`) | 2 | 1.1, 1.3, 2.1, **2.5**, 1.7: empty dashboard → add → tap the expiry field (opens the picker: US-2 blocker regression) → save → row and counters update; seeded items give the right counter per status |
| **Total** | **26** | |

Notes:
- `AddFoodFlowTest` uses the real app database through `AppContainer` and clears it before and after each test. It sets `notificationPermissionAsked = true` so the first-run permission dialog does not cover the UI. The permission dialog itself is checked by hand (Q23).
- The picker day cell is selected in a way that does not depend on the device locale (a naive day-number match breaks in vi-VN on days where day = month, e.g. 12 Dec, because every cell contains "tháng 12").
- ⚠️ `AddFoodFlowTest` and `SharedPreferencesSettingsRepositoryTest` **erase the app's data and settings** on the device they run on. Run the instrumented tests **before** manual QA, not during it.
- `app/build.gradle.kts` now has a `constraints { }` block (all variants) that aligns `kotlinx-coroutines-core` with the catalog version, so the release APK ships the version the tests ran against. Without it, the app APK shipped 1.9.0 (transitive) while the test APK expected 1.11.0, and every `runBlocking`/Compose test crashed with `NoSuchMethodError`. No new artifact was added.

## 3. Results

Run by the lead on 2026-12-07 (after the review fixes), emulator `Medium_Phone_API_37.0` (Android 17, API 37), commit on branch `test/phase-7-testing`:

| Command | Result |
|---|---|
| `./gradlew lint test assembleDebug` | BUILD SUCCESSFUL – **120 unit tests, 0 failures** |
| `./gradlew connectedDebugAndroidTest` | BUILD SUCCESSFUL – **26 instrumented tests, 0 failures, 0 skipped** |

Production bugs found by the automated tests: **none**. Bugs found during manual QA (§4) are filed as GitHub issues with the `bug` label.

Not covered by automation (manual QA only): the system permission dialog, notification appearance, tapping a notification, dark theme, TalkBack, rotation.

## 4. Manual QA checklist

Run on the emulator or a phone with the debug APK (`./gradlew installDebug`). Fill **Result** with ✅ Pass / ❌ Fail and add notes. A ❌ becomes a GitHub issue labelled `bug`.

Setup: fresh install (or *Settings → Apps → FridgeWise → Clear storage*), Android 13+ device for the permission rows. Run the instrumented tests first – they wipe the app's data.

### US-1 Inventory dashboard

| # | AC | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| Q1 | 1.3 | Open the app on a fresh install | Empty state "Tủ lạnh đang trống" with an add button | | |
| Q2 | 1.1 | Add 4 items expiring: yesterday, today, today+2, today+10 | Counters: Còn trong tủ 3, Dùng hôm nay 1, Sắp hết hạn 1, Hết hạn 1 | | |
| Q3 | 1.2 | Look at the list | Rows sorted by expiry date ascending; each shows name, quantity + unit, date dd/MM/yyyy, coloured status badge | | |
| Q4 | 1.4 | Type "sua" when an item "Sữa" exists | "Sữa" is shown (accent- and case-insensitive) | | |
| Q5 | 1.5 | Tap "Ngăn đông", then a status chip | Only matching items are shown; counters do **not** change | | |
| Q6 | 1.8 | Search for "xyz" | "Không tìm thấy" state (different from the empty fridge state) | | |
| Q7 | 1.6 | Swipe a row away, then tap *Hoàn tác* | Item disappears, snackbar "Đã xoá …" appears; Hoàn tác restores it | | |
| Q8 | 1.6 | Swipe a row away and wait for the snackbar to close | Item stays deleted | | |
| Q9 | 1.7 | Add / edit / delete an item, return to the dashboard | List and counters update without refresh | | |

### US-2 Add food

| # | AC | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| Q10 | 2.1 | Tap the + button | Form "Thêm thực phẩm"; purchase date = today; storage = Ngăn mát; price empty | | |
| Q11 | 2.1 | Tap the expiry date field (anywhere on it) and the calendar icon | The date picker opens both ways (regression check for the US-2 blocker) | | |
| Q12 | 2.2 | Leave the name blank, tap Lưu | Not saved; "Vui lòng nhập tên" | | |
| Q13 | 2.3 | Expiry before purchase date, tap Lưu | Not saved; "Hạn dùng phải sau hoặc bằng ngày mua" | | |
| Q14 | 2.4 | Quantity 0, "-1", "abc", "1,555" | Not saved; error under quantity | | |
| Q15 | 2.6 | Price "-5" / "abc" → error; price empty → saves | As described | | |
| Q16 | 2.5 | Valid input, tap Lưu | Back on the dashboard; the new item and counters are visible | | |
| Q17 | – | Rotate the screen with the form half filled and the picker open | Input and picker are kept | | |

### US-3 Detail & edit

| # | AC | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| Q18 | 3.1 | Tap an item | Detail shows all fields, status badge, days left; price "Không có" when empty | | |
| Q19 | 3.2 | Tap Sửa | Same form, pre-filled, same validation | | |
| Q20 | 3.3 | Change the name and expiry, save, go back | Detail and dashboard show new values | | |
| Q21 | 3.4 | Tap Xoá → Huỷ, then Xoá → Xoá | Huỷ keeps the item; Xoá deletes and returns to the dashboard | | |
| Q22 | – | Double-tap back / Lưu quickly | No blank screen, no double navigation | | |

### US-4 Expiry reminder

| # | AC | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| Q23 | 4.5 | Fresh install on Android 13+, open the app | System notification permission dialog appears once | | |
| Q24 | 4.5 | Deny it, open Settings (gear icon) | *Nhắc hạn sử dụng* is off with an explanation and "Mở cài đặt" | | |
| Q25 | 4.5 | Grant it via "Mở cài đặt", come back | Warning disappears; the toggle can be turned on | | |
| Q25b | 4.5 | After a denial, turn *Nhắc hạn sử dụng* on in Settings, deny again | System dialog appears again; after denying, the toggle stays off and the warning + "Mở cài đặt" are shown | | |
| Q26 | 4.4 | Toggle off, kill the app, reopen Settings | Still off (persists) | | |
| Q27 | 4.1 | With reminders on: `adb shell dumpsys jobscheduler \| findstr fridgewise` | One job for the app (no duplicates after reopening) | | |
| Q28 | 4.2 | Have ≥ 6 items TODAY/SOON; in Settings toggle *Nhắc hạn sử dụng* off then on (re-enqueue runs the work right away) | One notification "N món sắp hết hạn", max 5 lines + "+N món khác" | | |
| Q29 | 4.3 | Only FRESH/EXPIRED items; toggle the reminder off then on | No notification | | |
| Q30 | 4.6 | Tap the notification (app in background and app killed) | App killed → opens on the dashboard. App in background → resumes the screen you were on, form input kept | | |

### Cross-cutting (NFR)

| # | NFR | Steps | Expected | Result | Notes |
|---|---|---|---|---|---|
| Q31 | NFR-3 | Switch the system to dark mode | All screens readable; status colours keep contrast | | |
| Q32 | NFR-3 | TalkBack on the dashboard row and swipe delete | Row is read with status; "Xoá" custom action exists | | |
| Q33 | NFR-1 | Airplane mode, use every screen | Everything works offline | | |
| Q34 | NFR-2 | Look through every screen | All UI text in Vietnamese | | |

US-5 (recipe suggestions, *Could*) is not in v1.0, so it has no QA rows.
