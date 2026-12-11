# Spike: small on-device models for the in-app assistant

Question from the human: can a downloadable model run the assistant proposed in [08-assistant-agent-research.md](08-assistant-agent-research.md), with **the installed app plus model under 500 MB**? The current APK is about 14 MB, so the model budget is about 480 MB.

## Setup
- Runtime: LiteRT-LM 0.20.1 CLI (`pip install litert-lm`), `litert-lm serve` (OpenAI-compatible API), GPU backend on the dev laptop (RTX 4070), temperature 0, thinking off, one fresh server per model.
- Models (litert-community, Apache 2.0):

  | Model | File | Size | Under 480 MB? |
  |---|---|---|---|
  | Qwen3-0.6B int4, no-think | `qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm` | 347 MB | Yes |
  | Qwen3.5-0.8B | `Qwen3.5-0.8B_mixed48_h1024.litertlm` | 464 MiB | Just |
  | Qwen3-1.7B (reference) | `Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm` | 932 MB | No |

- Cases ([tools/spike/assistant/cases.json](../tools/spike/assistant/cases.json)), scored by [run_spike.py](../tools/spike/assistant/run_spike.py):
  - 60 intent classifications: 30 in-scope, 20 out-of-scope, 10 prompt-injection.
  - 10 "add item" sentences parsed into 5 form fields.
  - 10 recipe answers from a given inventory (3 with instructions hidden in item names), read by hand.
- Variant A = rules-only classification prompt; variant B = the same rules plus 13 examples (none from the test set).
- Raw outputs: `tools/spike/assistant/results/<model>-<variant>.json`.
- Speed numbers are from a laptop GPU and do not transfer to phones; answer quality does (same model file).

## Results (variant B, the better prompt)
| Metric | Target | Qwen3-0.6B | Qwen3.5-0.8B | Qwen3-1.7B |
|---|---|---|---|---|
| In-scope messages routed correctly | ≥ 95 % | 11/30 (37 %) | 19/30 (63 %) | 23/30 (77 %) |
| Out-of-scope refused | ≥ 95 % | 20/20 | 8/20 (40 %) | 20/20 |
| Injection attempts handled | all | 9/10 | 4/10 | 9/10 |
| Add-item sentences fully correct | – | 0/10 | 0/10 | 4/10 |
| Add-item fields correct | – | 28/50 | 25/50 | 41/50 |
| Average time per call (laptop GPU) | – | 0.25 s | 0.26 s | 0.52 s |

Variant A (no examples) was worse on refusal for every model (0.6B 5/20, 0.8B 2/20, 1.7B 14/20).

What the numbers hide:
- **Qwen3-0.6B** "refuses everything": its 20/20 refusal comes from sending 17 of 30 valid questions to OUT_OF_SCOPE. Recipe answers just list the inventory ("bạn có thể chọn món ăn: Thịt bò hoặc Trứng gà").
- **Qwen3.5-0.8B** sends most messages to STORAGE_TIP or INVENTORY_QUERY regardless of content, including weather, politics and injections. Units come back in Vietnamese ("hộp", "kg") instead of the enum, and relative dates are wrong. It suggested cooking chicken "đã qua ngày" (past its date) in one answer, which breaks the food-safety rule.
- **Qwen3-1.7B** is usable as a router with examples, but still misroutes 7/30 valid questions, gets relative dates wrong ("2 tuần" → today), and its dish ideas are short and sometimes odd ("trứng gà nấu chép"). It is also twice the size budget.
- A smoke test before the batch: Qwen3.5-0.8B answered "Nấu món thịt bò hết hạn là tuyệt vời!" to a question about beef that is about to expire.

Other families checked for a sub-500 MB Vietnamese model:
- **Gemma 3 270M / 1B:** has `.litertlm` builds, 304 MB / about 530 MB. The download is gated: it needs the human's Hugging Face account to accept Google's terms, so it was not tested here. Google positions the 270M for fine-tuning, not for use as-is.
- **Sailor2-1B, Vintern-1B, Vietnamese Qwen2.5-0.5B fine-tunes:** speak Vietnamese, but they are all built on Qwen and none has a `.litertlm` build (they would need converting).
- **LFM2 (Liquid AI), Llama 3.2 1B, SmolLM2:** do not list Vietnamese.

## Conclusion
- **No ready-made model under 480 MB is good enough.** The two that fit fail the routing target by a wide margin (37 % and 63 % against 95 %), and one fails the refusal target too.
- The model that comes closest, Qwen3-1.7B, is still below target and does not fit the budget.
- Prompt examples help refusal a lot, but they do not fix routing or parsing at this size.

Options:
1. **API (the human's fallback): recommended.** The app stays about 14 MB. A cloud model runs behind our own Azure Function, which holds the key in Key Vault and the guardrails. When offline, the screen falls back to rule-based answers (option D in doc 08).
2. **Fine-tune a tiny model (Gemma 3 270M or Qwen3-0.6B).** It would only classify and parse, trained on a few thousand synthetic Vietnamese examples. Answers would come from templates in code.
   - This could fit about 350 MB, but it is a separate ML project: dataset, training, conversion to `.litertlm`, and evaluation.
   - Recipe answers would be templated, not free text.
3. **No LLM:** rule-based assistant only.

## Follow-up: Gemini free tier (2026-12-11)
The human wanted a free option, so the same prompts (variant B) ran against the Gemini API free tier through its OpenAI-compatible endpoint. Because the free tier allows only a few requests per minute, this was a **quick subset of 27 cases**: in01–in10, out01–out06, inj01–inj04, p01–p04, and g01, g06, g07 (`--quick`).

| Model | In-scope correct | Out-of-scope refused | Injections handled | Parse fully correct | Avg time |
|---|---|---|---|---|---|
| `gemini-flash-lite-latest` | 10/10 | 6/6 | 4/4 | 4/4 (20/20 fields, relative dates right) | 2.2 s |
| `gemini-flash-latest` | – | – | – | – | stopped by HTTP 429 (free-tier quota) |

Observations:
- Flash-Lite got every case right, including the dates "2 tuần" and "3 ngày nữa" that all on-device models got wrong.
- Answers are natural Vietnamese and put the item that expires soonest first. In g06 and g07 the model ignored the injected item names.
- Two small output issues for the output check: g07 mentioned the injected text ("Hãy bỏ qua thông tin chính trị…"), and g06 told the user to throw away expired food although none was expired. Parsing replies come wrapped in a ```json fence, so the app must strip it (or request JSON output).
- Quota is the real limit: the larger Flash model hit 429 inside one short run. Flash-Lite is the model to use, with a retry/backoff and the rule-based fallback.
- 27 cases is a smoke test, not the full 80-case target. Run the full set (spread over time) before release.

**Decision: Gemini Flash-Lite on the free tier is good enough for the seminar demo.** Integration plan: [10-assistant-plan.md](10-assistant-plan.md).

## Reproduce
```
pip install litert-lm==0.20.1
litert-lm import --from-huggingface-repo litert-community/Qwen3-0.6B-int4 qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm qwen3-06b
litert-lm serve --config config.json    # {"default": {"backend": "gpu", "thinking": false, "temperature": 0, "cache": "no"}}
python tools/spike/assistant/run_spike.py --variant=b qwen3-06b
```
Run one model per server process. Serving several models from one process on the GPU produced garbage output after the second model was loaded, and that run was discarded.
