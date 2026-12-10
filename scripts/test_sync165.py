import datetime
import json
import os
import sys
import tempfile
import unittest
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sync165  # noqa: E402

SAMPLE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "testdata", "165-sample.csv")
TODAY = datetime.date(2026, 12, 10)


def sample_text():
    with open(SAMPLE, encoding="utf-8") as f:
        return f.read()


class NormalizeHostTest(unittest.TestCase):
    def test_cleans_values_seen_in_dataset(self):
        cases = {
            "BBHHSHF.cc": "bbhhshf.cc",
            "?shopgroovy.top": "shopgroovy.top",
            "https://h5.twpentaz.cc": "h5.twpentaz.cc",
            "\tqywin88.com": "qywin88.com",
            "maxstrategye.com ": "maxstrategye.com",
            "www.yournamecom.com#profile": "www.yournamecom.com",
            "sm-shopmsbest.top/www": "sm-shopmsbest.top",
            "example.com:8443/x": "example.com",
            "example.com.": "example.com",
        }
        for raw, want in cases.items():
            self.assertEqual(sync165.normalize_host(raw), want, raw)

    def test_rejects_non_hosts(self):
        for raw in ["", "   ", "localhost", "中文.tw", "a..b"]:
            self.assertIsNone(sync165.normalize_host(raw), raw)


class ParseCsvTest(unittest.TestCase):
    def test_parses_saved_sample(self):
        hosts = sync165.parse_csv(sample_text())
        self.assertIn("bbhhshf.cc", hosts)
        self.assertIn("h5.twpentaz.cc", hosts)
        self.assertIn("sm-shopmsbest.top", hosts)
        self.assertIn("qywin88.com", hosts)
        self.assertTrue(all(sync165.HOST_RE.match(h) for h in hosts))
        self.assertFalse(any(h.startswith("﻿") for h in hosts))
        self.assertGreater(len(hosts), 30)

    def test_keeps_shared_platform_hosts(self):
        hosts = sync165.parse_csv(sample_text())
        self.assertTrue(any(h.endswith(".netlify.app") for h in hosts))
        self.assertNotIn("netlify.app", hosts)
        self.assertNotIn("github.io", hosts)

    def test_missing_domain_column_fails(self):
        with self.assertRaises(sync165.SyncError):
            sync165.parse_csv("a,b\n1,2\n")


class DropCoveredTest(unittest.TestCase):
    def test_drops_children_of_listed_parent_only(self):
        hosts = {"evil.shop", "a.evil.shop", "b.c.evil.shop", "x.netlify.app", "y.netlify.app"}
        self.assertEqual(
            sync165.drop_covered(hosts),
            ["evil.shop", "x.netlify.app", "y.netlify.app"],
        )


class BuildTest(unittest.TestCase):
    def test_first_run(self):
        doc = sync165.build(["a.com", "b.com"], None, TODAY)
        self.assertEqual(doc, {"version": 1, "updatedAt": "2026-12-10", "blockDomains": ["a.com", "b.com"]})

    def test_unchanged_returns_none(self):
        existing = {"version": 3, "updatedAt": "2026-11-01", "blockDomains": ["a.com"]}
        self.assertIsNone(sync165.build(["a.com"], existing, TODAY))

    def test_changed_bumps_version(self):
        existing = {"version": 3, "updatedAt": "2026-11-01", "blockDomains": ["a.com"]}
        self.assertEqual(sync165.build(["a.com", "b.com"], existing, TODAY)["version"], 4)

    def test_empty_fails(self):
        with self.assertRaises(sync165.SyncError):
            sync165.build([], None, TODAY)

    def test_shrink_over_half_fails(self):
        existing = {"version": 1, "blockDomains": [f"d{i}.com" for i in range(10)]}
        with self.assertRaises(sync165.SyncError):
            sync165.build(["d0.com", "d1.com", "d2.com", "d3.com"], existing, TODAY)
        self.assertIsNotNone(sync165.build([f"d{i}.com" for i in range(5)], existing, TODAY))


class MainTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.out = os.path.join(self.dir.name, "blocklist-165.json")

    def tearDown(self):
        self.dir.cleanup()

    def run_main(self, payload):
        with mock.patch.object(sync165, "resolve_download_url", return_value="https://x"), \
                mock.patch.object(sync165, "_get", return_value=payload.encode("utf-8")):
            return sync165.main(["sync165.py", self.out])

    def test_writes_file_from_sample(self):
        self.assertEqual(self.run_main(sample_text()), 0)
        with open(self.out, encoding="utf-8") as f:
            doc = json.load(f)
        self.assertEqual(doc["version"], 1)
        self.assertIn("bbhhshf.cc", doc["blockDomains"])

    def test_keeps_old_file_on_empty_result(self):
        old = {"version": 7, "updatedAt": "2026-11-01", "blockDomains": ["a.com"]}
        with open(self.out, "w", encoding="utf-8") as f:
            json.dump(old, f)
        self.assertNotEqual(self.run_main("﻿民國年月,網域,網站性質,法律依據,聲請單位\n"), 0)
        with open(self.out, encoding="utf-8") as f:
            self.assertEqual(json.load(f), old)


if __name__ == "__main__":
    unittest.main()
