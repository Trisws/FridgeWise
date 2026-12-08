# 01 – Requirements: FridgeWise Lite v1.0

> Phase 2 – Requirements. Source: [00-product-brief.md](00-product-brief.md). Backlog: GitHub Issues (labels `story`, `priority:*`).

## 1. Domain definitions

All dates are local calendar dates (`LocalDate`) in the device time zone. `today` comes from an injectable `Clock`, never from `LocalDate.now()` inside logic.

`daysLeft = expiryDate − today` (in days)

| Expiry status | Rule | Vietnamese label | Counter |
|---|---|---|---|
| `EXPIRED` | `daysLeft < 0` | Đã hết hạn | "Hết hạn / cần dọn" |
| `TODAY` | `daysLeft == 0` | Dùng hôm nay | "Dùng hôm nay" |
| `SOON` | `1 ≤ daysLeft ≤ 3` | Sắp hết hạn | "Sắp hết hạn" |
| `FRESH` | `daysLeft > 3` | Còn tốt | – |

- **In stock** counter = number of items that are **not** `EXPIRED` (`FRESH + SOON + TODAY`).
- An item expiring today is **not** expired.
- Storage locations: `FRIDGE` (Ngăn mát), `FREEZER` (Ngăn đông).
- Units (fixed list): `cái`, `g`, `kg`, `ml`, `l`, `hộp`, `gói`, `chai`, `quả`.

## 2. User stories

Priority uses MoSCoW: **M**ust, **S**hould, **C**ould, **W**on't (this release).

### US-1 Inventory dashboard — **Must**

> As a household member, I want to see a summary and a list of everything in my fridge and freezer, so that I know what to use first.

| # | Acceptance criteria (Given / When / Then) |
|---|---|
| 1.1 | **Given** items exist, **when** I open the app, **then** I see 4 counters: *Còn trong tủ* (in stock), *Dùng hôm nay* (today), *Sắp hết hạn* (≤ 3 days), *Hết hạn / cần dọn* (expired), computed with the rules in §1. |
| 1.2 | **Given** items exist, **when** the dashboard loads, **then** each row shows name, quantity + unit, expiry date and an expiry status badge, sorted by expiry date ascending. |
| 1.3 | **Given** no items exist, **when** I open the app, **then** I see an empty state with a call to add food. |
| 1.4 | **Given** items exist, **when** I type in the search box, **then** only items whose name contains the text (case- and accent-insensitive) are shown. |
| 1.5 | **Given** items exist, **when** I select a storage chip (Tất cả / Ngăn mát / Ngăn đông) and/or a status chip, **then** the list shows only matching items. Counters always reflect **all** items, not the filtered list. |
| 1.6 | **Given** an item in the list, **when** I swipe it away, **then** it is deleted, a snackbar "Đã xoá …" with *Hoàn tác* appears, and tapping *Hoàn tác* restores it. |
| 1.7 | **Given** I add, edit or delete an item, **when** I return to the dashboard, **then** counters and list update immediately without manual refresh. |
| 1.8 | **Given** filters return nothing, **when** the list is empty, **then** I see a "no matching items" state (distinct from 1.3). |

### US-2 Add food manually — **Must**

> As a user who just came back from shopping, I want to quickly add an item with its expiry date, so that the app can track it.

| # | Acceptance criteria |
|---|---|
| 2.1 | **Given** the dashboard, **when** I tap the add button, **then** an "Thêm thực phẩm" form opens with fields: name, quantity, unit, purchase date (default today), expiry date, storage (default Ngăn mát), price (optional, VND). |
| 2.2 | **Given** the name is blank, **when** I tap Lưu, **then** the item is not saved and the field shows "Vui lòng nhập tên". |
| 2.3 | **Given** expiry date < purchase date, **when** I tap Lưu, **then** the item is not saved and the expiry field shows "Hạn dùng phải sau hoặc bằng ngày mua". |
| 2.4 | **Given** quantity ≤ 0 or not a number, **when** I tap Lưu, **then** the item is not saved and the field shows an error. |
| 2.5 | **Given** valid input, **when** I tap Lưu, **then** the item is stored in Room, I return to the dashboard, and the new item and counters are visible. |
| 2.6 | **Given** price is filled, **when** it is negative or not a number, **then** an error is shown; when empty, the item saves with no price. |

### US-3 Food detail & edit — **Must**

> As a user, I want to see and correct an item's details, so that my inventory stays accurate.

| # | Acceptance criteria |
|---|---|
| 3.1 | **Given** the dashboard, **when** I tap an item, **then** a detail screen shows all fields, the expiry status and days left. |
| 3.2 | **Given** the detail screen, **when** I tap Sửa, **then** the same form as US-2 opens pre-filled, with the same validation rules. |
| 3.3 | **Given** I save an edit, **when** I go back, **then** detail and dashboard show the new values. |
| 3.4 | **Given** the detail screen, **when** I tap Xoá, **then** a confirmation dialog appears; *Xoá* deletes and returns to the dashboard, *Huỷ* keeps the item. |
| 3.5 | **Given** the item no longer exists (e.g. deleted), **when** the detail screen loads, **then** a "not found" state is shown with a way back. |

### US-4 Expiry reminder — **Must**

> As a busy user, I want one daily notification about food that expires soon, so that I don't have to remember to check.

| # | Acceptance criteria |
|---|---|
| 4.1 | **Given** reminders are enabled, **when** the app starts, **then** a unique periodic WorkManager job (~every 24 h) is scheduled (KEEP policy, no duplicates). |
| 4.2 | **Given** the job runs and ≥ 1 item is `TODAY` or `SOON`, **then** exactly **one** summary notification is posted listing those items (name + days left), at most 5 lines plus "+N món khác". |
| 4.3 | **Given** the job runs and no item is `TODAY` or `SOON`, **then** no notification is posted. |
| 4.4 | **Given** the settings screen, **when** I toggle *Nhắc hạn sử dụng* off, **then** the periodic job is cancelled; toggling on re-schedules it. The setting persists across restarts. |
| 4.5 | **Given** Android 13+ and permission not granted, **when** I enable reminders, **then** the app requests `POST_NOTIFICATIONS`; if denied, the toggle stays off and an explanation is shown. |
| 4.6 | **Given** I tap the notification, **then** the app opens on the dashboard. |

### US-5 Recipe suggestions — **Could**

> As a user, I want recipe ideas that use what I already have, so that I cook before food expires.

| # | Acceptance criteria |
|---|---|
| 5.1 | **Given** the app is installed, **then** ~10 Vietnamese home recipes with ingredient lists are seeded locally. |
| 5.2 | **Given** items in stock, **when** I open *Gợi ý món*, **then** recipes are ranked by number of matching non-expired ingredients (desc), ties broken by fewest missing. |
| 5.3 | **Given** a recipe, **then** it shows which ingredients I have and which are missing. |
| 5.4 | **Given** no items in stock, **then** recipes are still listed with all ingredients marked missing. |

### Won't have (v1.0)

Auth, OCR, cloud sync, family sharing, reels, spending reports — see [product brief §5](00-product-brief.md#out-of-scope--future-work-from-the-full-fridgewise-proposal).

## 3. Non-functional requirements

| ID | Requirement |
|---|---|
| NFR-1 | Fully offline; no network permission. |
| NFR-2 | UI strings in Vietnamese via `strings.xml`; code and docs in English. |
| NFR-3 | Light and dark theme; edge-to-edge; min touch target 48 dp; content descriptions on icons. |
| NFR-4 | Expiry logic is a pure function with unit tests; time via injectable `Clock`. |
| NFR-5 | `./gradlew lint test assembleDebug` passes on every PR (CI). |
| NFR-6 | Dashboard renders ≤ 500 items smoothly (lazy list with stable keys). |

## 4. Traceability

| Story | Issue | Sprint |
|---|---|---|
| US-1 Inventory dashboard | [#1](https://github.com/Trisws/FridgeWise/issues/1) | 1 |
| US-2 Add food | [#2](https://github.com/Trisws/FridgeWise/issues/2) | 1 |
| US-3 Detail & edit | [#3](https://github.com/Trisws/FridgeWise/issues/3) | 2 |
| US-4 Expiry reminder | [#4](https://github.com/Trisws/FridgeWise/issues/4) | 2 |
| US-5 Recipe suggestions | [#5](https://github.com/Trisws/FridgeWise/issues/5) | 3 (if time) |
