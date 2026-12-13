# Changelog

All notable changes to FridgeWise Lite are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.2.1] - 2026-12-13

### Fixed
- The APK attached to the GitHub release now reaches Gemini: CI builds it with the Firebase config and a registered App Check debug token from repository secrets (`firebase_app_check_debug_token`, read by Firebase only in debuggable builds), so a demo phone can install it and use the assistant without any setup.

## [1.2.0] - 2026-12-12

### Added
- "Trợ lý Tủ lạnh" in-app assistant (dashboard → Trợ lý): dish ideas from food that expires first, questions about the inventory, adding an item from one sentence (opens the add form pre-filled; the user still taps Lưu), and storage tips. Anything else gets a fixed refusal ([docs/10-assistant-plan.md](docs/10-assistant-plan.md)).
- Gemini Flash-Lite through Firebase AI Logic (free tier, App Check) when Firebase is configured in `local.properties`; a rule-based offline engine otherwise, and as fallback when offline or over quota (#19).

### Changed
- The app now has the `INTERNET` permission, used only by the assistant. Everything else still works offline.

### Known issues
- The APK attached to this release is built by CI without Firebase config, so its assistant runs in offline mode. The Gemini path works in a local debug build with `firebase.*` in `local.properties` and a registered App Check debug token.

## [1.1.0] - 2026-12-08

### Changed
- Redesigned UI based on UX research ([docs/07-redesign-research.md](docs/07-redesign-research.md)): calm off-white/deep-green theme with Be Vietnam Pro font; one summary card with an urgency bar replaces the four counter tiles and the status chip row; the inventory is grouped into Hết hạn / Dùng hôm nay / Sắp hết hạn / Còn tươi with relative times; Fridge/Freezer as a segmented control (#17).
- Detail screen: status hero card with days left and a shelf-life progress bar; Sửa / Đã dùng hết in a bottom action bar.
- Add/edit form: fields grouped into cards, Save button pinned at the bottom.

### Added
- Quick expiry chips (+3 ngày, +1 tuần, +1 tháng) and a quantity stepper (− / +) in the add/edit form.

## [1.0.1] - 2026-12-08

### Fixed
- The expiry-date picker is now fully Vietnamese (title, weekday and month names) on devices set to another language (#13).

## [1.0.0] - 2026-12-08

First release of FridgeWise Lite: a small offline Android app that tracks household fridge food and expiry dates.

### Added
- Inventory dashboard with Fresh / Expiring soon / Expired counters, status filter chips and accent-insensitive search (US-1, #1).
- Add food manually with validation: name, quantity, unit, category, storage place, expiry date and optional price (US-2, #2).
- Food detail, edit and delete with confirmation, plus swipe-to-delete with undo from the dashboard (US-3, #3).
- Daily expiry reminder notification (WorkManager, once per 24 h) with a settings toggle and a first-run notification permission request (US-4, #4).
- Dark mode, Vietnamese UI, content descriptions on status badges.
- Offline-first: all data lives in a local Room database; the app has no INTERNET permission.

### Known issues
- The Material 3 date picker follows the device language, so it is English on a non-Vietnamese device.
- Recipe suggestions (US-5, #5) are not part of this release.

[Unreleased]: https://github.com/Trisws/FridgeWise/compare/v1.2.1...HEAD
[1.2.1]: https://github.com/Trisws/FridgeWise/compare/v1.2.0...v1.2.1
[1.2.0]: https://github.com/Trisws/FridgeWise/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/Trisws/FridgeWise/compare/v1.0.1...v1.1.0
[1.0.1]: https://github.com/Trisws/FridgeWise/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/Trisws/FridgeWise/releases/tag/v1.0.0
