# T06 URL extraction + domain utils (registrable domain, lookalike)
Phase 1 · Deps: T01

## Goal
Pure functions to pull URLs out of message text and judge whether a domain imitates an official one.

## Do
- `app/src/main/java/com/msgguard/rules/UrlExtractor.kt`: find URLs with/without scheme, full-width chars normalised, trailing punctuation stripped
- `app/src/main/java/com/msgguard/rules/DomainUtils.kt`: host, registrable domain (handles .com.tw/.gov.tw/.org.tw), punycode (xn--) flag, lookalike check (contains gov/tax/post tokens but not under allowlisted domain; edit distance <= 2 to an allowlisted domain)
- `app/src/test/java/com/msgguard/rules/UrlExtractorTest.kt`, `app/src/test/java/com/msgguard/rules/DomainUtilsTest.kt`

## Done when
- Both tests pass with >= 20 cases total, including `gov.tw.example.top`, `mof-gov.top`, `etax.nat.gov.tw` (not lookalike), `www.ｇｏｖ.tw`, URL without scheme, `xn--` host

## Findings
-
