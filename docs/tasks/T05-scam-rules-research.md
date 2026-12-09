# T05 Research Taiwan scam patterns -> bundled rules.json with sources
Phase 1 · Deps: T01 · Uses: app/src/main/java/com/msgguard/model/RuleSet.kt

## Goal
First real rule set, based on current Taiwan scam patterns (fake government/tax refund, fake parcel, fake investment, account frozen, installment cancel, fake relative), each category traceable to a source.

## Do
- Web research: 165 反詐騙, 刑事警察局, 數位發展部, recent news; prefer official sources
- `app/src/main/assets/rules.json`: version 1, allowDomains (gov.tw + major TW banks/post/carriers), riskyTlds, shortenerDomains, keywords, blockDomains (known examples)
- `docs/rules-sources.md`: per category, source URLs + access date
- `app/src/test/java/com/msgguard/model/BundledRulesTest.kt`: loads the asset file via RuleSet.parse

## Done when
- BundledRulesTest passes; counts: keywords >= 30, riskyTlds >= 10, shortenerDomains >= 10, allowDomains >= 15
- Every category in rules-sources.md has >= 1 source URL

## Findings
-
