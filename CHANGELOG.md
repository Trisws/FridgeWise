# Changelog

All notable changes to FridgeWise Lite are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.0.1] - 2026-12-08

### Fixed
- The expiry-date picker is now fully Vietnamese (title, weekday and month names) on devices set to another language (#13).

### Changed
- Known issue from 1.0.0 about the English date picker is resolved.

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

[Unreleased]: https://github.com/Trisws/TaskMate/compare/v1.0.1...HEAD
[1.0.1]: https://github.com/Trisws/TaskMate/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/Trisws/TaskMate/releases/tag/v1.0.0
