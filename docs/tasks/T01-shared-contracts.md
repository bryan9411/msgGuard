# T01 Shared contracts: models + RuleSet JSON parsing
Phase 0 · Deps: — · Uses: SPEC.md (Data Model) · ⚠ adds kotlinx-serialization plugin + runtime

## Goal
Define the types every later card shares, and parse/validate rules JSON so bundled and downloaded rules use one format.

## Do
- `app/build.gradle.kts`, `build.gradle.kts`: add kotlinx-serialization plugin + json runtime
- `app/src/main/java/com/msgguard/model/Models.kt`: IncomingMessage, PrefilterResult, VerdictLevel (SCAM/SUSPICIOUS/SAFE), VerdictSource (RULE/AI), Verdict, AlertRecord
- `app/src/main/java/com/msgguard/model/RuleSet.kt`: RuleSet + `RuleSet.parse(json): RuleSet?` (ignore unknown keys, null on invalid/missing version)
- `app/src/test/java/com/msgguard/model/RuleSetParserTest.kt`

## Done when
- `./gradlew testDebugUnitTest --tests '*RuleSetParserTest'` passes: valid sample parses; missing version -> null; unknown keys ignored; malformed JSON -> null
- `./gradlew lint compileDebugKotlin` pass

## Findings
- kotlinx-serialization plugin 2.5.0 (matches Kotlin) + json runtime 1.13.0; chose it over android `org.json`, which is stubbed in JVM unit tests
- `RuleSet.version` is `Int` and required; all list fields default to empty, `updatedAt` defaults to ""
- `parse` returns null on `SerializationException` / `IllegalArgumentException` (malformed JSON, missing or wrong-typed version)
- `AlertRecord.domain` is nullable (alert may have no URL)
