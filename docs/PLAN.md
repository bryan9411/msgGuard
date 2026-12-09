# Msg Guard Build Plan

How to continue: take the first unchecked card whose deps are ticked; read only that card and the files it names; implement only that card (one commit); run its "Done when"; tick it here and record decisions in its Findings. If a spike (S) disproves an assumption, stop and propose a SPEC/PLAN change.
⚠ = ask the user before coding (new dependency or product decision).

## Phase 0: Foundation + risk spikes
- [x] T01 Shared contracts: models + RuleSet JSON parsing (dep: —) ⚠deps kotlinx-serialization
- [x] T02 (S) Emulator + NotificationListener captures SMS/fake notifications (dep: T01)
- [x] T03 (S) OpenAI verdict: JSON output, latency, tokens per call (dep: T01) ⚠deps OkHttp, needs owner's key
- [ ] T04 (S) 165 / data.gov.tw scam URL dataset is stably downloadable (dep: —)

## Phase 1: Detect and warn with rules
- [ ] T05 Research Taiwan scam patterns -> bundled rules.json with sources (dep: T01)
- [ ] T06 URL extraction + domain utils (registrable domain, lookalike) (dep: T01)
- [ ] T07 Rule engine prefilter -> PrefilterResult (dep: T05, T06)
- [ ] T08 Listener v2: app allowlist, dedupe, warning notification, debug fake-notification hook (dep: T02, T07)
- [ ] T09 Setup screen: notification access, notification + overlay permission, battery exemption (dep: T08)
- [ ] T10 Floating bubble service: translucent, drag, edge snap, idle fade, status color, tap opens app (dep: T09) ⚠persistent "protection on" notification wording

## Phase 2: AI verdict
- [ ] T11 OpenAI client v2: prompt, JSON parsing, 8s timeout, rule fallback (dep: T03)
- [ ] T12 Pipeline: prefilter -> AI -> notify, skip AI when all URLs allowlisted (dep: T08, T11)

## Phase 3: Today's alerts, rule updates, release
- [ ] T13 AlertRecord on-device store, cleared at midnight (dep: T12)
- [ ] T14 Home screen: protection status + today's alerts + bubble badge (dep: T10, T13)
- [ ] T15 Daily rules.json download worker with bundled fallback (dep: T07) ⚠deps WorkManager; repo must be public
- [ ] T16 Signed release APK + zh-TW family install guide (dep: T14, T15) ⚠keystore handling

## Phase 4: Official scam URL sync
- [ ] T17 GitHub Actions daily cron -> rules/blocklist-165.json (dep: T04)
- [ ] T18 App downloads and merges blocklist into RuleSet (dep: T15, T17)
