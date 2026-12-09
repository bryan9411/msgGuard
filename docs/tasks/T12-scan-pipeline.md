# T12 Pipeline: prefilter -> AI -> notify
Phase 2 · Deps: T08, T11 · Uses: app/src/main/java/com/msgguard/listener/MessageListenerService.kt, app/src/main/java/com/msgguard/rules/Prefilter.kt, app/src/main/java/com/msgguard/ai/AiClient.kt, app/src/main/java/com/msgguard/notify/WarningNotifier.kt

## Goal
Only flagged messages hit OpenAI; AI decides the final warning, rules are the fallback.

## Do
- `app/src/main/java/com/msgguard/pipeline/ScanPipeline.kt`: injected AiClient + Notifier; not flagged -> stop; allowlisted-only URLs and no keyword -> stop; AI SAFE -> no notify; AI null -> notify rule verdict as SUSPICIOUS
- `app/src/main/java/com/msgguard/listener/MessageListenerService.kt`: delegate to ScanPipeline on a coroutine
- `app/src/test/java/com/msgguard/pipeline/ScanPipelineTest.kt`

## Done when
- ScanPipelineTest covers the 5 branches above with call counts (AI called 0/1 times as expected)
- Emulator: scam SMS -> warning with AI reason within 10s; normal SMS -> 0 AI calls (logcat)

## Findings
-
