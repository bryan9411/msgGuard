# Msg Guard MVP Spec

## 1. MVP Scope
- Goal: An elderly family member's Android phone shows a scam warning notification within 10 seconds of a scam message arriving via LINE, SMS, Messenger, WhatsApp, or email.
- In: NotificationListenerService on allowlisted apps (LINE, SMS, Messenger, WhatsApp, Gmail, Outlook, Yahoo Mail); others ignored
- In: On-device rule prefilter (gov.tw allowlist, lookalike domains, URL shorteners, risky TLDs, scam keywords); only flagged messages go to OpenAI
- In: OpenAI small-model verdict (SCAM / SUSPICIOUS / SAFE + short reason in Traditional Chinese)
- In: High-priority warning notification with reason; dedupe identical messages; zero API calls when idle
- In: Rules bundled in APK + daily download of rules.json from the project's GitHub repo, falling back to the bundled copy
- In: Home screen "Today's alerts" (source app, time, level, reason, domain; never message text), on-device only, cleared at midnight
- In: Setup screen with large text guiding notification access, overlay permission, and battery-optimization exemption
- In: iPhone-style translucent floating bubble (draggable, snaps to edge, fades when idle, grey when protection is off, tap opens app, red badge with today's alert count (assumed)); runs in a foreground service
- In: Owner's OpenAI key injected from local.properties via BuildConfig (never committed); monthly budget cap set in OpenAI dashboard (assumed)
- Out: iOS, Play Store, bubble turning red while a scam message is on screen (needs accessibility service), accessibility screen reading, browser URL interception, AI-written rules, storing message text, history beyond today, languages other than zh-TW
## 2. Data Model
- IncomingMessage (in-memory only): sourcePackage, title, text, urls[], postedAt, hash
- RuleSet (bundled asset + cached file): version, allowDomains[], blockDomains[], riskyTlds[], shortenerDomains[], keywords[], updatedAt
- PrefilterResult: flagged, matchedRules[]
- Verdict: level (SCAM/SUSPICIOUS/SAFE), reason, source (RULE/AI)
- AlertRecord (on-device, today only): id, sourceApp, time, level, reason, domain
- SeenCache (in-memory LRU, 200 entries): hash, seenAt
## 3. Pages & APIs
- Page `Home`: protection status + today's alerts list
- Page `Setup`: step-by-step notification access, overlay, and battery guide
- Overlay `Bubble`: floating status bubble drawn over other apps
- API `https://api.openai.com/v1/responses`: POST message text + URLs + matched rules -> JSON verdict
- API `https://raw.githubusercontent.com/<owner>/msg-guard/main/rules/rules.json`: GET daily rule update
- API `.../rules/blocklist-165.json` (Phase 4): GET daily scam URL list produced by a GitHub Actions cron
## 4. Phased Tasks
### Phase 1: Detect and warn with rules
- [ ] Research Taiwan scam patterns (165, CIB) and write initial rules.json with cited sources
- [ ] Rule engine: URL extraction, lookalike/TLD/shortener/keyword checks, unit tested
- [ ] Notification listener with app allowlist, dedupe, warning notification, and debug-only adb hook to post fake LINE/Gmail notifications
- [ ] Setup screen: notification access + overlay permission + battery-optimization guide
- [ ] Floating bubble foreground service: translucent, drag, edge snap, idle fade, protection-status color, tap opens app
### Phase 2: AI verdict
- [ ] OpenAI client: BuildConfig key, 8s timeout, JSON verdict parsing, fall back to rule result on error
- [ ] Pipeline: prefilter -> OpenAI -> notification; skip AI for messages whose URLs are all allowlisted
### Phase 3: Today's alerts, rule updates, release
- [ ] Store AlertRecord on device, clear at midnight; Home screen list + bubble alert-count badge
- [ ] Daily WorkManager download of rules.json with bundled fallback
- [ ] Signed release APK + zh-TW install guide for family
### Phase 4: Official scam URL sync
- [ ] Spike: verify a 165 / data.gov.tw scam URL dataset is stably downloadable
- [ ] GitHub Actions daily cron converting the dataset into blocklist-165.json
- [ ] App downloads and merges blocklist into RuleSet
