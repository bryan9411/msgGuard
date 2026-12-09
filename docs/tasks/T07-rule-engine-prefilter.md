# T07 Rule engine prefilter -> PrefilterResult
Phase 1 · Deps: T05, T06 · Uses: app/src/main/java/com/msgguard/model/*, app/src/main/java/com/msgguard/rules/*, app/src/main/assets/rules.json

## Goal
Decide on-device whether a message is worth sending to AI, with the matched rules as reasons.

## Do
- `app/src/main/java/com/msgguard/rules/Prefilter.kt`: `fun prefilter(msg: IncomingMessage, rules: RuleSet): PrefilterResult` (blockDomain, lookalike, riskyTld, shortener, keyword hits; allowlisted-only URLs noted)
- `app/src/main/java/com/msgguard/rules/RuleReason.kt`: matched rule -> short zh-TW reason text for notifications
- `app/src/test/resources/messages.json`: >= 10 scam + >= 10 normal zh-TW samples
- `app/src/test/java/com/msgguard/rules/PrefilterTest.kt`

## Done when
- PrefilterTest: all scam samples flagged, <= 1 normal sample flagged, every flag has >= 1 reason

## Findings
-
