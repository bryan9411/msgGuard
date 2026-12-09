# T04 (S) 165 / data.gov.tw scam URL dataset is stably downloadable
Phase 0 · Deps: —

## Why a spike
Assumption for Phase 4: an official, machine-readable, regularly updated list of scam domains/URLs (165 / NPA / data.gov.tw) exists and can be fetched without login by a GitHub Actions job.

## Do
- Search data.gov.tw / 165.npa.gov.tw / npa.gov.tw for scam URL datasets; download each candidate twice with curl
- `docs/spikes/165-dataset.md`: URL, format, fields, row count, last-updated date, update frequency, license (政府資料開放授權條款?)
- No app code

## Done when
- One `curl` command in the doc reproduces the download and yields >= 100 domains, or the doc states no usable source exists
- If unusable: stop and propose dropping/replacing Phase 4 (T17, T18)

## Findings
-
