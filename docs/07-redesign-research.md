# Redesign research – FridgeWise Lite v1.1

The human rated the v1.0 UI as unattractive and asked for references before any redesign. This note collects what comparable apps and UX case studies do, and turns it into design decisions for the redesign mockups.

## Sources
- UseItUp design spec (GitHub README, planning document, no test results): https://github.com/mohamedsaliharoshan-lab/SYNEX
- Save The Food case study (6-person student team, 10-user wireframe test): http://www.kensieyoung.com/projects/save-the-food
- App Store listings of shipped trackers (self-described, not independent reviews): FridgeUp!, ok2eat, Mind the Fridge, ReFridge, LeftoverMate, FridgeTrack, NoWaste, FridgeBuddy
- NN/g, "Card View vs. List View": https://www.nngroup.com/videos/card-view-vs-list-view/
- Android, Material 3 color and accessibility guidance: https://developer.android.com/design/ui/wear/guides/styles/color

Two case studies on Medium and a personal site could not be fetched (DNS failure) and are not used.

## What the references agree on
1. **Group by urgency, not by status counter.** FridgeUp! groups items into expired, expiring soon and still fresh; ok2eat has an "Eat me first" view; UseItUp sorts by soonest expiry into "Use today / Use soon / Fresh". The answer to "what do I eat first?" should be the first thing on screen.
2. **Relative time beats dates.** Rows show "2 days" rather than a date; the date is secondary (UseItUp).
3. **Color plus icon plus text, never color alone** (UseItUp, Material 3 accessibility guidance). Our v1.0 badges already do this; keep it.
4. **Storage location as tabs** (Fridge / Freezer) is the common top-level split (UseItUp, Save The Food, NoWaste, FridgeTrack).
5. **Lists over cards for the inventory.** NN/g: lists are space-efficient and easy to sort; cards group well but rank less clearly. Our v1.0 uses one heavy card per item plus four large colored counter tiles, which spends most of the first screen on numbers instead of food.
6. **Fast entry.** UseItUp targets "add an item in under 10 seconds" with quick shelf-life choices; Save The Food added barcode scanning after testing.
7. **One daily summary notification**, opening the app at the urgent group (UseItUp). v1.0 already sends one summary.
8. **Calm palette.** A food-tracker usability study changed a dark scheme that did not fit the subject; most shipped apps use a light, fresh base with status colors as accents only.

## Problems in v1.0 (from the QA screenshots)
- Four pastel counter tiles + two rows of filter chips take about 45% of the first screen before any food is visible.
- Every surface is tinted (green, peach, yellow, pink), so status colors lose meaning.
- Item cards are heavy; the colored left edge is the only list structure.
- Detail screen is a plain label/value table with a lot of empty space; actions are small icons in the top bar.
- Add form is a long column of identical outlined fields; nothing helps pick a date quickly.

## Design decisions for the mockups
| # | Decision | Reference | In v1.0 scope? |
|---|----------|-----------|----------------|
| D1 | One compact summary card (total + stacked urgency bar + 3 tappable counts) replaces the four tiles and the status chip row | 1, 5 | Yes – same data, same filters |
| D2 | Inventory grouped into sections: Hết hạn, Dùng hôm nay, Sắp hết hạn, Còn tươi | 1 | Yes – sorting/grouping only |
| D3 | Rows in one grouped list container; trailing relative time ("Còn 2 ngày") with the date under it, status icon kept | 2, 3, 5 | Yes |
| D4 | Fridge/Freezer as a segmented control | 4 | Yes – replaces the location chips |
| D5 | Neutral off-white base, one deep green brand color, status colors only on status elements | 8 | Yes – theme change |
| D6 | Detail: status hero card (days left + shelf-life progress) and a bottom action bar (Sửa / Xoá) | 2 | Yes – same actions |
| D7 | Add form grouped into cards, large Save button pinned at the bottom | 6 | Yes |
| D8 | Quick expiry chips (+3 ngày, +1 tuần, +1 tháng) | 6 | **New behaviour** – needs the human's OK |
| D9 | Quantity stepper (− / +) | 6 | **New behaviour** – needs the human's OK |
| D10 | Font Be Vietnam Pro (designed for Vietnamese diacritics) | – | Needs a font file in the app (no new library; bundled as a resource) |

Not taken: barcode/OCR scanning, recipes, sharing, widgets – all outside v1.0 and would need new libraries or a network.

## Implementation spec (approved by the human: "Duyệt, làm hết" – D1–D10)

Mockups: the "FridgeWise Lite redesign" canvas (Dashboard, Thêm thực phẩm, Chi tiết). Visual only plus D8/D9; no data-model, Room or navigation change.

### Tokens (`ui/theme`)
| Token | Light | Dark |
|---|---|---|
| background / surface | `#F5F6F2` | `#111512` |
| surfaceContainerLowest (cards, rows) | `#FFFFFF` | `#1A201C` |
| surfaceContainerHigh (segmented track) | `#E9ECE5` | `#252B27` |
| outlineVariant (card borders, dividers) | `#E3E7E0` | `#2E3631` |
| outline (field borders) | `#D5DBD2` | `#46504A` |
| onSurface / onSurfaceVariant | `#17211B` / `#5B6A60` | `#E3E8E3` / `#A9B5AD` |
| primary / onPrimary | `#1F5E3F` / `#FFFFFF` | `#8FD3A8` / `#0B2E1B` |
| primaryContainer / onPrimaryContainer | `#E6F2EA` / `#1F5E3F` | `#1E4A33` / `#CDEBD8` |
| status expired (container / content) | `#FDE4E2` / `#A1251C` | `#4A1D1A` / `#FFB4AB` |
| status today | `#FFE8D4` / `#A3400B` | `#4A2A12` / `#FFC08F` |
| status soon | `#FCEFC7` / `#8A5A00` | `#43330B` / `#F6C453` |
| status fresh | `#E2F1E6` / `#1F6B42` | `#173A26` / `#8FD3A8` |
| summary bar segments | fresh `#8FD3A8`, soon `#F6C453`, today `#FB923C`, expired `#F87171` | same |

Shapes: rows/cards 18–20 dp, fields 14 dp, summary card 24 dp, buttons fully rounded. Font: Be Vietnam Pro (`res/font`, OFL licence in `docs/licenses/`), weights 400/500/600/700, applied to the whole M3 type scale.

### Dashboard (D1–D5)
- Header: small date line ("Thứ Ba, 8 tháng 12", Vietnamese, from the injected clock) above the title "Tủ lạnh của tôi"; settings as a 44 dp outlined circle icon button.
- Summary card (primary background, onPrimary text): total + "món trong tủ", a "N cần chú ý" note (today + soon + expired), a stacked bar of the four statuses (weights = counts; hidden when total is 0) and three tappable counts (Dùng hôm nay, Sắp hết hạn, Đã hết hạn) that toggle the existing status filter; the selected one is highlighted. Keep content descriptions "<n> <summary label>" for all four numbers (tests use them).
- The status filter chip row is removed (the summary counts replace it). Search field: filled white, fully rounded, 48 dp.
- Storage filter: 3-segment control (Tất cả / Ngăn mát / Ngăn đông), same `onStorageFilterChange`.
- List: when no status filter is active, items are grouped under section headers in the order Hết hạn, Dùng hôm nay, Sắp hết hạn, Còn tươi (header = status icon + uppercase label in the status content color; empty groups hidden), sorted by days left. With a status filter: one group. Grouping is pure logic: put it in the ViewModel/UI-state layer and unit-test it.
- Row: 40 dp rounded-square avatar with the item's first letter on the status container color; name; "<qty> <unit> · <storage>"; trailing relative time in the status content color plus "HSD dd/MM" under it. Keep the badge's content description (status + days). Swipe-to-delete and undo unchanged.
- Extended FAB "Thêm thực phẩm" in primary.

### Add / edit form (D7–D9)
- Field groups as white cards: (1) name, quantity + unit; (2) expiry date with quick chips "+3 ngày", "+1 tuần", "+1 tháng" (set expiry = today + N; the selected chip is filled), the date field showing the relative time, and a "Ngày mua: … · Đổi" line that opens the purchase-date picker; (3) storage as two large radio tiles with icons; (4) optional price with a ₫ suffix.
- Quantity: the text field stays editable, with − / + buttons (step 1; − disabled at ≤ 1); the logic lives in the ViewModel and is unit-tested.
- Save button ("Lưu" label unchanged) pinned at the bottom of the screen, full width, 52 dp.
- Existing validation messages, date picker (Vietnamese, #13) and field labels stay; tests find fields by their labels.

### Detail (D6)
- Hero card in the status container color: avatar, name, "<qty> <unit> · <storage>", status label, big days-left number ("2 ngày nữa", "Hôm nay", "Quá 1 ngày"), "HSD dd/MM/yyyy", and a shelf-life progress bar ((today − purchase) / (expiry − purchase), clamped 0–1).
- Info list card: Số lượng, Ngày mua, Hạn sử dụng, Nơi bảo quản, Giá.
- Bottom action bar: "Sửa" (outlined) and "Đã dùng hết" (filled), which opens the existing delete confirmation. The top bar keeps only Back (one delete path instead of two).

### Rules
- Dark mode uses the dark tokens; contrast ≥ 4.5:1 for text.
- Keep every existing test green; update instrumented tests only where a removed element (status chip row) is referenced, never weaken an assertion.
- Previews for changed components.
