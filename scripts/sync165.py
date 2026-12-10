#!/usr/bin/env python3
"""Download the 165 blocked scam-site dataset (data.gov.tw 176455) and write
rules/blocklist-165.json as {version, updatedAt, blockDomains[]}.

Stdlib only. Keeps full hostnames (no collapse to registrable domain, see
docs/spikes/165-dataset.md). Exits non-zero and leaves the old file untouched
when the result is empty or shrinks by more than 50%.
"""
import csv
import datetime
import io
import json
import os
import re
import sys
import urllib.request

METADATA_URL = "https://data.gov.tw/api/v2/rest/dataset/176455"
FALLBACK_URL = (
    "https://opdadm.moi.gov.tw/api/v1/no-auth/resource/api/dataset/"
    "29E8E643-88ED-4952-B21E-BD42A3B7108C/resource/"
    "75BD952D-2F6C-4E5E-B8EE-353D13050B31/download"
)
DEFAULT_OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "rules", "blocklist-165.json")
DOMAIN_COLUMN = "網域"
HOST_RE = re.compile(r"^[a-z0-9-]+(\.[a-z0-9-]+)+$")
MAX_SHRINK = 0.5
TIMEOUT = 60


class SyncError(Exception):
    pass


def _get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "msg-guard-sync165"})
    with urllib.request.urlopen(req, timeout=TIMEOUT) as resp:
        return resp.read()


def resolve_download_url():
    """The resource UUID changes between releases; ask the metadata API first."""
    try:
        meta = json.loads(_get(METADATA_URL))
        url = meta["result"]["distribution"][0]["resourceDownloadUrl"]
        if url.startswith("https://"):
            return url
    except Exception as e:  # noqa: BLE001 - any metadata failure falls back
        print(f"metadata lookup failed, using fallback URL: {e}", file=sys.stderr)
    return FALLBACK_URL


def normalize_host(raw):
    """Return a lowercase hostname, or None if the value is not a usable host."""
    s = raw.strip().strip('"').strip().lower()
    s = s.lstrip("?")
    if "://" in s:
        s = s.split("://", 1)[1]
    s = re.split(r"[/?#:\s]", s, maxsplit=1)[0]
    s = s.strip(".")
    return s if HOST_RE.match(s) else None


def parse_csv(text):
    text = text.lstrip("﻿")
    reader = csv.DictReader(io.StringIO(text))
    if not reader.fieldnames or DOMAIN_COLUMN not in reader.fieldnames:
        raise SyncError(f"column {DOMAIN_COLUMN!r} not found in header {reader.fieldnames}")
    hosts = set()
    for row in reader:
        host = normalize_host(row.get(DOMAIN_COLUMN) or "")
        if host:
            hosts.add(host)
    return hosts


def drop_covered(hosts):
    """Drop hosts whose parent is also listed: suffix matching already covers them."""
    result = []
    for host in hosts:
        parts = host.split(".")
        if not any(".".join(parts[i:]) in hosts for i in range(1, len(parts) - 1)):
            result.append(host)
    return sorted(result)


def load_existing(path):
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return None


def build(domains, existing, today):
    """Return the new document, or None when nothing changed."""
    old_domains = (existing or {}).get("blockDomains") or []
    if not domains:
        raise SyncError("result is empty")
    if old_domains and len(domains) < len(old_domains) * (1 - MAX_SHRINK):
        raise SyncError(f"shrank from {len(old_domains)} to {len(domains)} domains (> {MAX_SHRINK:.0%})")
    if domains == old_domains:
        return None
    version = int((existing or {}).get("version") or 0) + 1
    return {"version": version, "updatedAt": today.isoformat(), "blockDomains": domains}


def write_atomic(path, doc):
    tmp = path + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=0)
        f.write("\n")
    os.replace(tmp, path)


def main(argv):
    out = os.path.abspath(argv[1] if len(argv) > 1 else DEFAULT_OUT)
    try:
        url = resolve_download_url()
        text = _get(url).decode("utf-8")
        domains = drop_covered(parse_csv(text))
        doc = build(domains, load_existing(out), datetime.date.today())
    except (SyncError, OSError, UnicodeDecodeError) as e:
        print(f"sync165 failed, keeping old file: {e}", file=sys.stderr)
        return 1
    if doc is None:
        print("no change")
        return 0
    write_atomic(out, doc)
    print(f"wrote {len(doc['blockDomains'])} domains, version {doc['version']} -> {out}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
