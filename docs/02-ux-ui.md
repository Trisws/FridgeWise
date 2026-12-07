# 02 – UX/UI Design: FridgeWise Lite v1.0

> Phase 3 – UX/UI. Inputs: [01-requirements.md](01-requirements.md). Skills used: `claude-android-ninja` (theming + accessibility quick refs), Android `edge-to-edge` guidance.
> UI language: Vietnamese. Status: **awaiting human approval** ⏸

## 1. Screen inventory

| ID | Screen (VI title) | Purpose | Stories |
|---|---|---|---|
| S1 | **Tủ lạnh của tôi** – Dashboard | Counters, search, filters, food list, swipe-to-delete + undo | US-1 |
| S2 | **Thêm thực phẩm** / **Sửa thực phẩm** – Food form | Create or edit an item with validation | US-2, US-3 |
| S3 | **Chi tiết** – Food detail | All fields, status, days left, edit, delete with confirm | US-3 |
| S4 | **Cài đặt** – Settings | Reminder toggle + notification permission | US-4 |
| S5 | **Gợi ý món** – Recipes *(Could)* | Recipes ranked by ingredients in stock | US-5 |
| – | System notification | Daily summary of items expiring soon | US-4 |

## 2. User flow

```mermaid
flowchart TD
    N([Daily notification]) -->|tap| D
    L([Launch app]) --> D[S1 Dashboard]
    D -->|FAB +| F[S2 Add form]
    F -->|Lưu valid| D
    F -->|Back| D
    D -->|tap item| DT[S3 Detail]
    DT -->|Sửa| E[S2 Edit form]
    E -->|Lưu| DT
    DT -->|Xoá → confirm| D
    DT -->|Back| D
    D -->|swipe| U{Snackbar: Hoàn tác?}
    U -->|Hoàn tác| D
    U -->|timeout| D
    D -->|top bar ⚙| S[S4 Settings]
    S -->|enable, API 33+| P{POST_NOTIFICATIONS}
    P -->|granted| S
    P -->|denied| S
    D -->|top bar 🍳| R[S5 Recipes]
```

Navigation: single-activity, Navigation Compose, routes `dashboard`, `food/new`, `food/{id}`, `food/{id}/edit`, `settings`, `recipes`.

## 3. Wireframes

Each screen supports **loading**, **empty**, **content** and **error** states. Room reads are local and fast, so loading is a brief centered progress indicator; errors are unexpected DB failures shown with a retry message.

### S1 Dashboard

```
Content                                  Empty (no items)
┌──────────────────────────────────┐     ┌──────────────────────────────────┐
│ Tủ lạnh của tôi          🍳  ⚙   │     │ Tủ lạnh của tôi          🍳  ⚙   │
├──────────────────────────────────┤     ├──────────────────────────────────┤
│ ┌───────────┐ ┌───────────┐      │     │ [ 0 Còn ] [ 0 Hôm nay ]          │
│ │ 12        │ │ 2         │      │     │ [ 0 Sắp ] [ 0 Hết hạn ]          │
│ │ Còn trong │ │ Dùng hôm  │      │     │                                  │
│ │ tủ        │ │ nay       │      │     │            ▢ (fridge)            │
│ └───────────┘ └───────────┘      │     │     Tủ lạnh đang trống           │
│ ┌───────────┐ ┌───────────┐      │     │  Thêm thực phẩm đầu tiên để      │
│ │ 3         │ │ 1         │      │     │  theo dõi hạn sử dụng.           │
│ │ Sắp hết   │ │ Hết hạn / │      │     │      [ + Thêm thực phẩm ]        │
│ │ hạn       │ │ cần dọn   │      │     │                                  │
│ └───────────┘ └───────────┘      │     └──────────────────────────────────┘
│ 🔍 Tìm thực phẩm…                │
│ (Tất cả)(Ngăn mát)(Ngăn đông)    │     No results (filters/search)
│ (Mọi trạng thái)(Hôm nay)(Sắp)…  │     ┌──────────────────────────────────┐
├──────────────────────────────────┤     │ …counters, search, chips…        │
│ ▌Sữa tươi           [Hôm nay]    │     │      Không tìm thấy thực phẩm    │
│ ▌1 chai · HSD 07/12  ❄/▢         │     │      phù hợp. [Xoá bộ lọc]       │
│ ▌Thịt bò            [Còn 2 ngày] │     └──────────────────────────────────┘
│ ▌500 g · HSD 09/12               │
│ ▌Trứng gà           [Còn 10 ngày]│     Loading: counters as placeholders,
│ ▌10 quả · HSD 17/12              │     centered CircularProgressIndicator.
│ ◀── swipe = delete               │
│                          ( + )   │     Error: EmptyState with ⚠ icon,
├──────────────────────────────────┤     "Không tải được dữ liệu" + [Thử lại]
│ Đã xoá "Thịt bò"      HOÀN TÁC   │  ← snackbar after swipe
└──────────────────────────────────┘
```

### S2 Food form (add / edit)

```
┌──────────────────────────────────┐   Validation errors (inline, under field)
│ ←  Thêm thực phẩm                │   ┌──────────────────────────────────┐
├──────────────────────────────────┤   │ Tên thực phẩm *                  │
│ Tên thực phẩm *                  │   │ [                              ] │
│ [ Sữa tươi                     ] │   │ ⚠ Vui lòng nhập tên              │
│ Số lượng *        Đơn vị         │   │ …                                │
│ [ 1          ]    [ chai     ▾ ] │   │ Hạn sử dụng *                    │
│ Ngày mua                         │   │ [ 01/12/2026                 📅 ] │
│ [ 07/12/2026                 📅] │   │ ⚠ Hạn dùng phải sau hoặc bằng    │
│ Hạn sử dụng *                    │   │   ngày mua                       │
│ [ 10/12/2026                 📅] │   └──────────────────────────────────┘
│ Nơi bảo quản                     │
│ (● Ngăn mát) (○ Ngăn đông)       │   Edit mode: title "Sửa thực phẩm",
│ Giá (VND, không bắt buộc)        │   fields pre-filled; loading shows
│ [ 32000                        ] │   progress until item is read.
│                                  │
│         [      Lưu      ]        │   Error (save failed): snackbar
└──────────────────────────────────┘   "Không lưu được, thử lại".
```

Dates use the M3 `DatePickerDialog`; display format `dd/MM/yyyy`.

### S3 Food detail

```
┌──────────────────────────────────┐   Not found
│ ←  Chi tiết            ✎   🗑    │   ┌──────────────────────────────────┐
├──────────────────────────────────┤   │ ←  Chi tiết                      │
│ Sữa tươi                         │   │            ⚠                     │
│ [ Dùng hôm nay ]                 │   │  Không tìm thấy thực phẩm này.   │
│                                  │   │      [ Về danh sách ]            │
│ Số lượng        1 chai           │   └──────────────────────────────────┘
│ Ngày mua        07/12/2026       │
│ Hạn sử dụng     07/12/2026       │   Delete confirm (ConfirmDialog)
│ Còn lại         0 ngày           │   ┌────────────────────────────┐
│ Nơi bảo quản    Ngăn mát         │   │ Xoá "Sữa tươi"?            │
│ Giá             32.000 ₫         │   │ Thao tác này không thể     │
│                                  │   │ hoàn tác.                  │
└──────────────────────────────────┘   │          Huỷ    [ Xoá ]    │
                                       └────────────────────────────┘
```

### S4 Settings

```
┌──────────────────────────────────┐   Permission denied (API 33+)
│ ←  Cài đặt                       │   ┌──────────────────────────────────┐
├──────────────────────────────────┤   │ Nhắc hạn sử dụng          [ ○ ]  │
│ Nhắc hạn sử dụng          [ ● ]  │   │ ⚠ Ứng dụng chưa được phép gửi    │
│ Mỗi ngày một thông báo về các    │   │   thông báo. Bật trong Cài đặt   │
│ món sắp hết hạn (≤ 3 ngày).      │   │   hệ thống. [Mở cài đặt]         │
└──────────────────────────────────┘   └──────────────────────────────────┘
```

### S5 Recipes *(Could)*

```
┌──────────────────────────────────┐
│ ←  Gợi ý món                     │
├──────────────────────────────────┤
│ Trứng chiên cà chua    Có 3/3    │
│ ✓ trứng  ✓ cà chua  ✓ hành       │
│ Canh rau muống         Có 1/3    │
│ ✓ rau muống  ✗ tỏi  ✗ chanh      │
└──────────────────────────────────┘
Empty stock: all ingredients ✗, list still shown.
```

### Notification

```
FridgeWise · now
3 món sắp hết hạn
• Sữa tươi – hôm nay
• Thịt bò – còn 2 ngày
• Sữa chua – còn 3 ngày
```

## 4. Design system

### 4.1 Color

Brand: **fresh leaf green** (primary), **sage** (secondary), **warm harvest yellow** (tertiary). Fixed brand scheme (dynamic color **off** by default) so the expiry colors stay consistent. Full light and dark M3 role sets live in `ui/theme/Color.kt`.

| Role | Light | Dark |
|---|---|---|
| primary / onPrimary | `#2F6B3C` / `#FFFFFF` | `#96D59E` / `#003916` |
| primaryContainer / on | `#B2F2B9` / `#00210B` | `#155226` / `#B2F2B9` |
| secondary / onSecondary | `#516350` / `#FFFFFF` | `#B8CCB5` / `#243424` |
| tertiary / onTertiary | `#7D5800` / `#FFFFFF` | `#F7BD48` / `#422C00` |
| error / onError | `#BA1A1A` / `#FFFFFF` | `#FFB4AB` / `#690005` |
| surface / onSurface | `#F7FBF2` / `#181D18` | `#101510` / `#E0E4DB` |
| outline / outlineVariant | `#717970` / `#C1C9BF` | `#8B9389` / `#414941` |

**Expiry status colors** (extended scheme `ExpiryColors`, exposed via `FridgeWiseTheme.expiryColors`; never hard-coded in composables). Status is always shown as **text + icon + color**, never color alone.

| Status | Light container / content | Dark container / content | Label |
|---|---|---|---|
| FRESH | `#C8F0CC` / `#0B3D17` | `#1E4D2A` / `#B7F0BF` | Còn N ngày |
| SOON | `#FFE08A` / `#3D2E00` | `#574400` / `#FFE08A` | Còn N ngày |
| TODAY | `#FFD0B0` / `#4A1F00` | `#6E3A12` / `#FFD0B0` | Hôm nay |
| EXPIRED | `#FFDAD6` / `#410002` | `#93000A` / `#FFDAD6` | Quá N ngày |

### 4.2 Typography

M3 default type scale with the system font (Roboto/Noto – full Vietnamese diacritics support).

| Use | Style |
|---|---|
| Screen titles | `titleLarge` |
| Counter number | `headlineMedium`, SemiBold |
| Counter label, chip | `labelLarge` |
| Item name | `titleMedium` |
| Item meta (qty, date) | `bodyMedium`, `onSurfaceVariant` |
| Badge | `labelMedium`, SemiBold |

### 4.3 Spacing & sizing (`ui/theme/Dimens.kt`)

8 dp grid: `xs 4` · `sm 8` · `md 16` · `lg 24` · `xl 32`. Screen horizontal padding 16 dp. Touch targets ≥ 48 dp. List row min height 72 dp.

### 4.4 Shapes

`extraSmall 4` · `small 8` (chips, badges) · `medium 12` (cards, rows) · `large 16` (dialogs, sheets) · `extraLarge 28` (FAB).

### 4.5 Components (`ui/components/`)

| Component | API (simplified) | Notes |
|---|---|---|
| `SummaryCard` | `(count, label, icon, containerColor, contentColor, onClick?)` | Tonal card; merged a11y label "12 Còn trong tủ" |
| `ExpiryBadge` | `(status, daysLeft)` | Pill with icon + VI label; colors from `ExpiryColors` |
| `FoodItemRow` | `(name, quantityText, expiryText, storage, status, daysLeft, onClick)` | 4 dp leading status stripe, storage icon, badge; whole row clickable |
| `StorageFilterChips` | `(selected: StorageLocation?, onSelect)` | Tất cả / Ngăn mát / Ngăn đông; single-select `FilterChip`s |
| `EmptyState` | `(icon, title, message, actionLabel?, onAction?)` | Used for empty, no-results, not-found and error |
| `ConfirmDialog` | `(title, message, confirmLabel, onConfirm, onDismiss)` | Destructive confirm uses `error` color |

Icons: local vector drawables (Material Symbols paths) – no icon library added.

### 4.6 Accessibility

- Every icon has a `contentDescription` from `strings.xml`, or `null` if decorative next to a text label.
- Rows and cards use `mergeDescendants` so TalkBack reads one sentence: "Sữa tươi, 1 chai, hạn 07/12, dùng hôm nay".
- Validation errors are announced (`isError` + `supportingText`).
- Contrast: all status pairs ≥ 4.5:1; dark theme supported; edge-to-edge with proper insets.
