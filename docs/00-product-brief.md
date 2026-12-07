# 00 – Product Brief: FridgeWise Lite

> Phase 1 – Inception. Owner: product/analyst role (AI-drafted, human-approved).

## 1. Problem

Households throw away food they already paid for. The main causes are simple:

- People **forget what is in the fridge**, especially items pushed to the back or into the freezer.
- People **don't notice expiry dates** until the food has already spoiled.
- Nobody has a quick view of "what should I use **today**".

The result is wasted money, wasted food, and duplicate purchases.

## 2. Target users

| Persona | Situation | Main need |
|---|---|---|
| **Student renting a room** | Small shared fridge, tight budget, cooks irregularly | Know what they own and what expires soon, so nothing goes to waste |
| **Young family** | Larger fridge + freezer, buys in bulk weekly | Overview of stock, prioritise what to cook first |
| **Busy worker** | Little time, shops on the way home | A daily reminder instead of checking the fridge manually |

## 3. Goals (v1.0 – FridgeWise Lite)

1. Let a user record fridge/freezer items in **under 30 seconds per item**.
2. Show, at a glance, **what is in stock, what to use today, what expires soon and what is already expired**.
3. **Remind** the user once a day about items expiring soon, without them opening the app.
4. Work **fully offline** with no account.
5. Serve as a complete, visible example of an **AI-agent-assisted SDLC** for the seminar.

## 4. Success metrics

| Metric | Target (demo / pilot with group members) |
|---|---|
| Time to add one item | ≤ 30 s (measured in manual QA) |
| Dashboard counters correct vs. manual count | 100 % on the QA data set |
| Daily reminder delivered when items are expiring | ≥ 1 notification/day on test devices when applicable |
| Crash-free sessions during QA | 100 % |
| Process completeness | Every phase has a doc in `docs/`, every story has an issue, branch, PR and review |

## 5. Scope

### In scope – v1.0 (offline, Room only)

1. **Inventory dashboard** – 4 summary counters, food list, search, filters, swipe-to-delete with undo.
2. **Add food manually** – name, quantity + unit, purchase/expiry dates, storage, optional price.
3. **Food detail & edit** – view, edit, delete with confirmation.
4. **Expiry reminder** – daily WorkManager job, one summary notification, settings toggle, Android 13+ notification permission.
5. *(Could-have)* **Recipe suggestions** – ~10 seeded local recipes ranked by available ingredients.

### Out of scope – future work from the full FridgeWise proposal

| Feature | Why not in v1.0 |
|---|---|
| Authentication / user accounts | Needs backend (Supabase); demo is offline |
| OCR receipt scanning | Needs camera + ML pipeline; large scope |
| Cloud sync (Supabase) | Offline-first demo; see ADR-001 |
| Family sharing | Depends on auth + sync |
| Recipe reels / video content | Content pipeline, out of demo scope |
| Spending reports | Needs reliable price history; price is captured but not reported |
| Barcode scanning, shopping list, smart quantity tracking | Nice-to-have, not core to the problem |

## 6. Constraints & assumptions

- Android only, minSdk 26, Kotlin + Jetpack Compose (Material 3), Room, WorkManager.
- UI language: **Vietnamese**. Code and docs: English.
- Single device, single user, no network.
- Dates are local calendar dates (no time of day) in the device time zone.
- Built by a small student team with AI agents; human approves design and release.

## 7. Risks

| Risk | Mitigation |
|---|---|
| Notifications blocked (Android 13+ permission, OEM battery savers) | Request permission in context; settings toggle; document limits |
| Expiry status edge cases (today, timezone) | Pure function with injectable `Clock` + unit tests |
| AI-generated code drifting from locked stack | `AGENTS.md` rules + reviewer agent on every PR |
| Scope creep from full proposal | Out-of-scope list above; no features beyond v1.0 |
