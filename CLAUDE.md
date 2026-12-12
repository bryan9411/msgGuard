# Msg Guard

## Commands
- Build: `./gradlew :app:assembleDebug`
- Typecheck: `./gradlew :app:compileDebugKotlin`
- Lint: `./gradlew :app:lintDebug`
- Test (single file): `./gradlew :app:testDebugUnitTest --tests "com.msgguard.model.RuleSetParserTest"`
- Test (all unit): `./gradlew :app:testDebugUnitTest`
- Test (165 sync script): `python3 -m unittest scripts/test_sync165.py`

## Plan
When asked to continue, follow the "How to continue" line at the top of docs/PLAN.md.
