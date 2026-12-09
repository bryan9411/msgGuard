# T11 OpenAI client v2: prompt, JSON parsing, 8s timeout, rule fallback
Phase 2 · Deps: T03 · Uses: app/src/main/java/com/msgguard/ai/*, T03 Findings, app/src/main/java/com/msgguard/model/Models.kt

## Goal
Production-ready AI verdict: minimal data sent, never blocks or crashes the listener.

## Do
- `app/src/main/java/com/msgguard/ai/PromptBuilder.kt`: zh-TW instructions, message text truncated to 1000 chars, URLs + matched rules included, no contact names/phone numbers sent
- `app/src/main/java/com/msgguard/ai/AiClient.kt`: interface `suspend fun judge(msg, prefilter): Verdict?`
- `app/src/main/java/com/msgguard/ai/OpenAiClient.kt`: implements AiClient, 8s total timeout, returns null on any error
- `app/src/test/java/com/msgguard/ai/PromptBuilderTest.kt`, `app/src/test/java/com/msgguard/ai/OpenAiClientTest.kt` (fake HTTP: timeout/500/malformed -> null)

## Done when
- Both tests pass; PromptBuilderTest asserts title/sender is not in the prompt and text <= 1000 chars

## Findings
-
