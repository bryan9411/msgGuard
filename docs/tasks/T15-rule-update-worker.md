# T15 Daily rules.json download with bundled fallback
Phase 3 · Deps: T07 · Uses: app/src/main/java/com/msgguard/model/RuleSet.kt, app/src/main/java/com/msgguard/listener/MessageListenerService.kt · ⚠ adds WorkManager; needs public GitHub repo URL from owner

## Goal
Rules update daily from GitHub without reinstalling; a bad download never breaks protection.

## Do
- `rules/rules.json` (repo root): published copy, same format as the asset
- `app/src/main/java/com/msgguard/update/RuleRepository.kt`: current = newest valid of (bundled, cached); save download only if it parses and version > current
- `app/src/main/java/com/msgguard/update/RuleUpdateWorker.kt`: daily periodic, network-connected constraint, GET raw URL
- `app/src/test/java/com/msgguard/update/RuleRepositoryTest.kt`

## Done when
- RuleRepositoryTest: newer valid -> used; older/invalid/empty -> bundled kept
- Emulator: bump version in GitHub file, force-run worker, logcat shows new version loaded

## Findings
-
