# T17 GitHub Actions daily cron -> rules/blocklist-165.json
Phase 4 · Deps: T04 · Uses: docs/spikes/165-dataset.md

## Goal
Official scam domains flow into the repo daily with no manual work.

## Do
- `scripts/sync165.py`: stdlib only; download dataset, normalise to registrable domains, dedupe, write `{version, updatedAt, blockDomains[]}`; exit non-zero and keep old file if result is empty or shrinks > 50%
- `scripts/test_sync165.py`: unittest with a saved sample of the dataset
- `.github/workflows/sync-165.yml`: daily cron + workflow_dispatch, commit only when file changed

## Done when
- `python3 -m unittest scripts/test_sync165.py` passes
- Local run writes `rules/blocklist-165.json` with >= 100 domains; manual workflow_dispatch run is green

## Findings
-
