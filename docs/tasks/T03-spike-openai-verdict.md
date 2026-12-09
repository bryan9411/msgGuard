# T03 (S) OpenAI verdict: JSON output, latency, tokens per call
Phase 0 · Deps: T01 · Uses: app/src/main/java/com/msgguard/model/Models.kt · ⚠ adds OkHttp; owner must put OPENAI_API_KEY in local.properties; confirm model choice

## Why a spike
Assumption: a small OpenAI model via the Responses API returns a schema-valid verdict JSON in < 8s for a few hundred tokens, accurate enough on zh-TW scam texts.

## Do
- `app/build.gradle.kts`: `buildConfig = true`, BuildConfig.OPENAI_API_KEY from local.properties (empty if missing); OkHttp
- `app/src/main/java/com/msgguard/ai/OpenAiClient.kt`: POST /v1/responses with JSON-schema structured output -> Verdict
- `app/src/main/java/com/msgguard/ai/VerdictParser.kt`: response JSON -> Verdict? (pure)
- `app/src/test/java/com/msgguard/ai/VerdictParserTest.kt`; `app/src/test/java/com/msgguard/ai/OpenAiLiveTest.kt` runs only when key present and `-PliveAi` set
- Check current OpenAI model list/pricing at implementation time; pick the cheapest that passes

## Done when
- VerdictParserTest passes; live test on 100 inline samples (60 scam, 40 normal): 100% correct, max latency < 8s
- Findings record model, avg input/output tokens, estimated NT$ per 100 messages

## Findings
- Model: `gpt-5.4-mini` (default, `OpenAiClient.DEFAULT_MODEL`), picked for accuracy over cost: $0.75 / $4.50 per 1M in/out tokens (third-party price lists, Dec 2026; verify on OpenAI pricing). Cheaper fallback to compare: `gpt-5.4-nano` ($0.20 / $1.25). GPT-5 mini/nano are being retired, so they were not used.
- Request: Responses API, `text.format` json_schema strict {level enum, reason}, `reasoning.effort=low`, `store=false`, 8s callTimeout, input capped at 1000 chars.
- Live test: `./gradlew :app:testDebugUnitTest --tests "com.msgguard.ai.OpenAiLiveTest" -PliveAi [-PaiModel=gpt-5.4-nano]`
- Live result (2026-12-10, gpt-5.4-mini): 10/10 correct, latency 920–3314ms (max 3.3s), avg 288 input / 37 output tokens per call.
- Re-run with 23 samples of 2026 patterns (LINE takeover/驗證碼, 假客服加LINE, 假檢警, 假交友投資, AI 選股, 假發票中獎/ETC/補助, 兼職按讚, 聲音複製後續匯款) + hard negatives (官方連結帳單、刷卡通知、165 宣導、家人轉帳): 23/23 correct, max 3.2s, avg 295/43 tokens. 
- Owner decision: samples raised to 100 (`LiveAiSamples.kt`: 60 scam incl. AI-era variants — deepfake/voice-clone follow-ups, AI trading bots, prompt injection, obfuscated LINE ID, lookalike domain, fake AI app APK, English phishing; 40 normal incl. hard negatives) and pass bar raised to 100%. Two consecutive runs: 100/100, max 3.9s, avg 290/45 tokens. Only 1 scam came back SUSPICIOUS instead of SCAM (gambling ad) — still counted as flagged.
- Out of reach for text-only: image content, voice/video calls themselves, context-free openers ("在嗎？").
- Cost: 288×$0.75/1M + 37×$4.50/1M ≈ US$0.00038 per message ≈ US$0.038 ≈ NT$1.2 per 100 messages (at 32 NT$/US$).
