# T18 App downloads and merges blocklist into RuleSet
Phase 4 · Deps: T15, T17 · Uses: app/src/main/java/com/msgguard/update/RuleRepository.kt, app/src/main/java/com/msgguard/update/RuleUpdateWorker.kt, app/src/main/java/com/msgguard/rules/Prefilter.kt

## Goal
Domains from the official list trigger a warning even when no keyword matches.

## Do
- `app/src/main/java/com/msgguard/update/RuleRepository.kt`: also fetch/cache blocklist-165.json; merged RuleSet = rules.blockDomains ∪ blocklist (allowDomains always win)
- `app/src/main/java/com/msgguard/update/RuleUpdateWorker.kt`: download both files
- `app/src/test/java/com/msgguard/update/RuleRepositoryTest.kt`: merge cases

## Done when
- RuleRepositoryTest: merged contains both sources; allowlisted domain never blocked; invalid blocklist ignored
- Emulator: message containing a domain from the downloaded list -> warning

## Findings
-
