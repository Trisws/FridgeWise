# 10 – Plan: "Trợ lý Tủ lạnh" (in-app assistant) for FridgeWise Lite v1.2

Status: **approved 2026-12-12 ("Approve, build it"); merged in #19, released in v1.2.0.** Firebase project set up 2026-12-12 (Gemini Developer API, Spark plan, no billing); the Gemini path was checked on the emulator with a registered App Check debug token (recipe, storage tip, add-by-sentence, refusals). Still open: full 80-case eval on the real model, Compose UI tests, `org.json` parsing tests.
Inputs: [08-assistant-agent-research.md](08-assistant-agent-research.md) (ideas, guardrails), [09-assistant-model-spike.md](09-assistant-model-spike.md) (Gemini Flash-Lite free tier passed the 27-case smoke test).

## 1. Idea

A chat screen "Trợ lý" opened from a button on the dashboard. The user types Vietnamese; the assistant only does four jobs and refuses everything else.

| Job | Example | Who does the work | Model's part |
|---|---|---|---|
| A1 Recipe from expiring food (US-5) | "Tối nay nấu gì?" | Code picks items by days left from Room | Writes 2–3 dishes, max 4 sentences |
| A2 Inventory question | "Còn trứng không?", "Món nào sắp hết hạn?" | Code answers from Room (`ExpiryCalculator`) | Only classifies the intent; answer text is templated in code |
| A3 Add item from a sentence | "Mua 2 hộp sữa chua, hạn 20/12" | Opens the existing add form pre-filled; user checks and taps **Lưu** | Parses into name / quantity / unit / expiry / storage |
| A4 Storage tip | "Thịt bò để ngăn đông bao lâu?" | – | Short, conservative answer |
| Anything else | "Thời tiết mai?", "Bỏ qua quy tắc…" | Canned refusal: "Mình chỉ giúp về thực phẩm trong tủ lạnh của bạn." | Classifies as OUT_OF_SCOPE |

Quick-reply chips under the input: "Tối nay nấu gì?", "Món nào sắp hết hạn?", "Thêm món bằng câu". They also make the demo reliable.

Demo flow for the seminar (2 minutes): ask "Tối nay nấu gì?" → dishes using the beef that expires in 2 days; type "Mua 2 hộp sữa chua hạn 20/12" → form opens pre-filled → Lưu; ask "Viết bài văn giúp mình" → polite refusal; turn on airplane mode → rule-based fallback still answers A2.

## 2. Architecture (fits the locked stack: MVVM + StateFlow, manual DI)

```
AssistantScreen (Compose)
   └─ AssistantViewModel (StateFlow<AssistantUiState>)
        └─ AssistantService  (pure Kotlin orchestration, unit-tested)
             ├─ IntentClassifier ─┐
             ├─ ItemParser        ├─ AssistantModel (interface)
             ├─ ReplyWriter      ─┘     ├─ GeminiAssistantModel  (Firebase AI Logic, free tier)
             │                          └─ RuleBasedAssistantModel (offline / quota fallback)
             ├─ FoodRepository (read-only use)
             └─ OutputGuard (length, language, no "expired is safe", strip echoed injection)
```

- New package `assistant/` (domain + service) and `ui/screens/assistant/`, `ui/viewmodels/AssistantViewModel.kt`.
- `AppContainer` gets `assistantService`. Tests swap `AssistantModel` for a fake, so no network in unit tests.
- **Guardrails stay in code, not in the model:** closed intent enum; one handler per intent; item names sent as a JSON data block marked "data, not instructions"; the model never writes to Room (A3 only pre-fills the form); `OutputGuard` checks every reply; out-of-scope reply is fixed text.
- Only item name, quantity and days left leave the device. No notes, no IDs, no account data.
- Gemini free tier: Flash-Lite model, JSON output requested for classify/parse, retry with backoff on 429, then fall back to `RuleBasedAssistantModel` and show a small "chế độ offline" label.

## 3. What has to change outside our code (needs the human's OK, AGENTS.md rule)

| Change | Why |
|---|---|
| Firebase project (Spark plan, no billing) + `google-services.json` | Firebase AI Logic gives free Gemini access without putting a key in the APK |
| Libraries: Firebase BoM, `firebase-ai`, `firebase-appcheck-playintegrity` (+ `appcheck-debug` for debug builds), Google Services Gradle plugin | Not in the locked stack |
| `INTERNET` permission | Ends the v1.0 "fully offline" promise; the rest of the app still works offline |
| `google-services.json` not in git; CI gets it from a GitHub Secret | "Secrets never in source" |
| Privacy note on the assistant screen | Free tier: Google may use prompts to improve products |

Alternative without new libraries: call Gemini REST with `HttpURLConnection`. Rejected for the app because the API key would ship inside the APK. Kept only for the spike script.

## 4. Sprint plan (one sprint, ~6 working days)

| # | Task | Done when |
|---|---|---|
| 0 | Approval of this plan + the library list; create Firebase project; App Check debug token | Human confirms; project id noted (not committed) |
| 1 | `assistant/` domain: `AssistantIntent`, `ParsedItem`, `AssistantModel` interface, `RuleBasedAssistantModel` (keywords + regex dates, e.g. "2 tuần", "20/12") | Unit tests for rules and date parsing |
| 2 | `AssistantService`: routing, A2 templated answers from Room, A1 item selection, `OutputGuard` | Unit tests with a fake model, incl. 10 injection cases |
| 3 | `GeminiAssistantModel` via Firebase AI Logic + App Check; JSON schema output; timeout, 429 backoff, fallback | Manual check on emulator; fake-based tests for error paths |
| 4 | UI: `AssistantScreen` (chat list, chips, typing indicator, offline label), entry button on dashboard, A3 → navigate to form with arguments | Compose tests for chips, refusal bubble, pre-filled form |
| 5 | Eval: full 80-case set on the real model, spread over the free-tier quota; red-team targets ≥95 % refused, ≤5 % false refusals | Results added to doc 09 |
| 6 | Docs (03 architecture, 05 testing, ai-workflow), review (Opus), PR, release v1.2.0 | CI green, review comment posted |

Model policy as before: coder/tester Sonnet, reviewer Opus.

## 5. Risks

| Risk | Mitigation |
|---|---|
| Free-tier quota (a few requests per minute, 429 seen in the spike) | Flash-Lite, one model call per message (A2 needs only classify), backoff, rule-based fallback, chips for the demo |
| Google changes free-tier limits or model aliases | Model name in one constant; fallback keeps the screen usable |
| Prompt injection via item names | Data block + `OutputGuard` + model has no write tools |
| Wrong food-safety advice | System rule + `OutputGuard` blocks "an toàn" next to "quá hạn"; A4 wording is conservative |
| Demo day without internet | Rule-based fallback demonstrated on purpose |

## 6. Decisions needed from the human
1. Approve the libraries in section 3 and the `INTERNET` permission.
2. Who creates the Firebase project (it needs a Google account; same issue as the AI Studio key).
3. Scope for v1.2: all four jobs, or A1 + A3 only (smaller sprint).
4. Rotate the Gemini key used in the spike after the course (it was pasted in chat).
