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
- VerdictParserTest passes; live test on 10 inline samples (5 scam, 5 normal): >= 9 correct, max latency < 8s
- Findings record model, avg input/output tokens, estimated NT$ per 100 messages

## Findings
-
