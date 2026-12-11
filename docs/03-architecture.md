# 03 – Architecture: FridgeWise Lite v1.0

> Phase 4 – Architecture. Inputs: [01-requirements.md](01-requirements.md), [02-ux-ui.md](02-ux-ui.md). Decisions: [adr/](adr/).

## 1. Layers

```mermaid
flowchart TD
    subgraph UI["UI layer (Compose, Navigation Compose)"]
        S[Screens<br/>Dashboard · Form · Detail · Settings · Recipes]
        C[Components<br/>SummaryCard · FoodItemRow · …]
    end
    subgraph VM["ViewModel layer"]
        V[ViewModels<br/>StateFlow&lt;UiState&gt; + events]
    end
    subgraph DATA["Data layer"]
        R[Repositories<br/>FoodRepository · SettingsRepository · RecipeRepository]
        D[DAOs<br/>FoodItemDao · RecipeDao]
        DB[(Room<br/>AppDatabase)]
        P[(SharedPreferences<br/>settings)]
        L[Pure logic<br/>ExpiryCalculator]
    end
    subgraph BG["Background"]
        W[ExpiryReminderWorker<br/>WorkManager periodic]
        N[ReminderNotifier]
        SCH[ReminderScheduler]
    end
    DI[[di/AppContainer<br/>manual DI, holds Clock]]

    S --> V
    S --> C
    V --> R
    V --> L
    R --> D --> DB
    R --> P
    W --> R
    W --> L
    W --> N
    V -->|toggle| SCH --> W
    DI -.provides.-> V
    DI -.provides.-> W
```

Rules:
- Dependencies point **down only**. UI never touches DAOs; DAOs never know about UI.
- ViewModels expose one `StateFlow<UiState>` per screen; one-off events (snackbar, navigation) via `Channel`-backed `Flow`.
- Room `Flow` queries make the dashboard reactive: any insert/update/delete updates counters and list immediately (AC 1.7).
- Time comes from an injected `java.time.Clock`; logic receives `today: LocalDate`. No `LocalDate.now()` without a clock.

## 2. Packages (`com.example.fridgewise`)

```
data/
  model/        StorageLocation, ExpiryStatus, FoodUnit, FoodItem (domain), ExpiryCalculator (pure)
  entity/       FoodItemEntity (+ RecipeEntity, IngredientEntity if US-5)
  dao/          FoodItemDao (+ RecipeDao)
  db/           AppDatabase, Converters (LocalDate <-> epochDay)
  repository/   FoodRepository (interface) + RoomFoodRepository, SettingsRepository, RecipeRepository
di/             AppContainer (+ FridgeWiseApplication holds it)
work/           ExpiryReminderWorker, ReminderScheduler, ReminderNotifier
ui/
  screens/      dashboard/, form/, detail/, settings/, recipes/, FridgeWiseNavHost
  components/   reusable composables (Phase 3)
  viewmodels/   one ViewModel per screen + ViewModelFactory helpers
  theme/        Color, ExpiryColors, Type, Shape, Dimens, Theme
```

`data/model` and `work/` extend the package list in `AGENTS.md` (updated in this phase).

## 3. Data model

```mermaid
erDiagram
    FOOD_ITEM {
        long id PK "autoGenerate"
        string name "NOT NULL, trimmed"
        double quantity "> 0"
        string unit "FoodUnit name"
        long purchaseDate "epochDay"
        long expiryDate "epochDay, >= purchaseDate"
        string storage "FRIDGE | FREEZER"
        long priceVnd "nullable"
        long createdAt "epoch millis"
    }
    RECIPE {
        long id PK
        string name
        string description
    }
    RECIPE_INGREDIENT {
        long recipeId FK
        string ingredientName "normalized"
    }
    RECIPE ||--o{ RECIPE_INGREDIENT : has
```

- `RECIPE` / `RECIPE_INGREDIENT` only if US-5 is done (Sprint 3).
- Expiry status is **derived**, never stored: `ExpiryCalculator.status(expiryDate, today)`.
- Index on `expiryDate` (list is sorted by it).

### ExpiryCalculator (pure)

```kotlin
object ExpiryCalculator {
    const val SOON_THRESHOLD_DAYS = 3
    fun daysLeft(expiry: LocalDate, today: LocalDate): Int
    fun status(expiry: LocalDate, today: LocalDate): ExpiryStatus   // EXPIRED <0, TODAY =0, SOON 1..3, FRESH >3
    fun summary(items: List<FoodItem>, today: LocalDate): InventorySummary // inStock, today, soon, expired
}
```

## 4. Key flows

**Dashboard:** `FoodRepository.observeAll(): Flow<List<FoodItem>>` → `DashboardViewModel` combines with search query + filters + `today` → `DashboardUiState(summary, items, filters, isLoading, error)`.

**Swipe delete + undo:** VM deletes and keeps the removed item in memory; snackbar *Hoàn tác* re-inserts it with the same id.

**Reminder:**
1. `FridgeWiseApplication.onCreate` → `ReminderScheduler.sync(enabled)`; enabled → `enqueueUniquePeriodicWork("expiry-reminder", KEEP, 24h)`; disabled → `cancelUniqueWork`.
2. `ExpiryReminderWorker.doWork()` reads all items, filters `TODAY`/`SOON` via `ExpiryCalculator`, and asks `ReminderNotifier` to post one summary notification (or nothing).
3. WorkManager persists periodic work across reboots on its own.

## 5. Dependencies (added in Sprint 1/2, all from the locked stack)

| Purpose | Library |
|---|---|
| Database | `androidx.room` 2.8.x (runtime, ktx, compiler via KSP) |
| ViewModel / lifecycle | `androidx.lifecycle` viewmodel-compose, runtime-compose |
| Navigation | `androidx.navigation:navigation-compose` |
| Background work | `androidx.work:work-runtime-ktx` (required by US-4) |
| Tests | JUnit 4, `kotlinx-coroutines-test`, `androidx.test.ext:junit`, `room-testing`, `work-testing`, `compose ui-test-junit4` |

Assistant (v1.2, approved by the human on 2026-12-12): Firebase BoM 35.3.0 with `firebase-ai` and App Check (`firebase-appcheck-playintegrity`, debug-only `firebase-appcheck-debug`). No google-services plugin: `di/FirebaseSetup` initialises Firebase from `BuildConfig` values read from `local.properties` or CI env.

Settings use plain `SharedPreferences` (no DataStore) to avoid a new library – see ADR-002.

## 5a. Assistant (`assistant/`)

```
AssistantScreen → AssistantViewModel → AssistantService ─┬─ primary: GeminiAssistantModel (only when Firebase is configured)
                                                         ├─ fallback: RuleBasedAssistantModel (offline)
                                                         ├─ FoodRepository (read only)
                                                         └─ OutputGuard (model text only)
```
- Closed intents: RECIPE, INVENTORY_QUERY, ADD_ITEM, STORAGE_TIP, APP_HELP, OUT_OF_SCOPE. Out-of-scope and inventory answers are fixed text written in code.
- Only item name, quantity, unit and days left leave the device. The model never writes to Room: ADD_ITEM navigates to `food/new?name=…` and the form view model pre-fills from `SavedStateHandle`.
- A cloud failure (timeout 15 s, quota, network, setup error) falls back to the rule engine for that message, and QUOTA/OFFLINE pause the cloud model for 60 s. Replies from the rule engine are marked "Chế độ offline".
- Recipe replies must name an inventory item and pass `OutputGuard` (length, Vietnamese, no "expired food is fine", no echoed injection), otherwise the rule engine writes the reply.

## 6. Error handling

- Repository calls are `suspend`/`Flow`; ViewModels catch exceptions and map them to `UiState.error` (shown via `EmptyState`) or a snackbar.
- Form validation is a pure function returning field errors; nothing invalid reaches Room.
- Worker failures return `Result.retry()` once, then `Result.failure()`; they never crash the app.
