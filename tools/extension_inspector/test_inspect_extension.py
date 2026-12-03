#!/usr/bin/env python3
"""Tests for inspect_extension.py (stdlib unittest; runs in Termux too).

Run:  python3 -I tools/extension_inspector/test_inspect_extension.py -v
"""

import hashlib
import io
import json
import os
import stat
import sys
import tempfile
import unittest
import warnings
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import inspect_extension as ie  # noqa: E402


def make_zip(entries, compression=zipfile.ZIP_DEFLATED):
    """entries: list of (name, bytes|str, unix_mode|None)."""
    buf = io.BytesIO()
    with warnings.catch_warnings():
        warnings.simplefilter("ignore")
        with zipfile.ZipFile(buf, "w", compression) as zf:
            for name, data, mode in entries:
                info = zipfile.ZipInfo(name, date_time=(2026, 1, 1, 0, 0, 0))
                info.compress_type = compression
                if mode is not None:
                    info.create_system = 3
                    info.external_attr = (mode & 0xFFFF) << 16
                zf.writestr(info, data)
    return buf.getvalue()


def patch_flag_bits(data, bits):
    out = bytearray(data)
    for sig, off in ((b"PK\x03\x04", 6), (b"PK\x01\x02", 8)):
        i = 0
        while (i := out.find(sig, i)) >= 0:
            flags = int.from_bytes(out[i + off:i + off + 2], "little") | bits
            out[i + off:i + off + 2] = flags.to_bytes(2, "little")
            i += 4
    return bytes(out)


def point_second_entry_at_first(data):
    out = bytearray(data)
    first = out.find(b"PK\x01\x02")
    second = out.find(b"PK\x01\x02", first + 4)
    out[second + 42:second + 46] = (0).to_bytes(4, "little")
    return bytes(out)


class Workspace(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.tmp = self._tmp.name
        self.out = os.path.join(self.tmp, "out")

    def tearDown(self):
        self._tmp.cleanup()

    def write_archive(self, data, name="ext.zip"):
        path = os.path.join(self.tmp, name)
        with open(path, "wb") as fh:
            fh.write(data)
        return path

    def codes(self, report):
        return {f["code"] for f in report["findings"]}

    def assert_rejected(self, data, code):
        path = self.write_archive(data)
        report = ie.inspect_archive(path, self.out)
        self.assertFalse(report["accepted"], report["findings"])
        self.assertFalse(report["extracted"])
        self.assertIn(code, self.codes(report))
        self.assertFalse(os.path.exists(self.out), "nothing may be written for a rejected archive")
        return report


class ValidationTests(Workspace):
    def test_path_traversal_rejected(self):
        self.assert_rejected(make_zip([("../evil.js", "x", None)]), "PATH_TRAVERSAL")

    def test_nested_traversal_rejected(self):
        self.assert_rejected(make_zip([("a/b/../../../evil.js", "x", None)]), "PATH_TRAVERSAL")

    def test_absolute_path_rejected(self):
        self.assert_rejected(make_zip([("/etc/evil.js", "x", None)]), "ABSOLUTE_PATH")

    def test_backslash_rejected(self):
        self.assert_rejected(make_zip([("..\\evil.js", "x", None)]), "BACKSLASH_IN_NAME")

    def test_drive_letter_rejected(self):
        self.assert_rejected(make_zip([("C:/evil.js", "x", None)]), "DRIVE_PATH")

    def test_symlink_rejected(self):
        self.assert_rejected(make_zip([("link.js", "/etc/passwd", stat.S_IFLNK | 0o777)]), "SYMLINK_ENTRY")

    def test_fifo_rejected(self):
        self.assert_rejected(make_zip([("pipe", "", stat.S_IFIFO | 0o644)]), "SPECIAL_FILE_ENTRY")

    def test_zip_bomb_ratio_rejected(self):
        self.assert_rejected(make_zip([("big.js", b"\0" * (2 * 1024 * 1024), None)]), "COMPRESSION_RATIO")

    def test_encrypted_entry_rejected(self):
        self.assert_rejected(patch_flag_bits(make_zip([("a.js", "x", None)]), 0x1), "ENCRYPTED_ENTRY")

    def test_duplicate_entry_rejected(self):
        self.assert_rejected(make_zip([("a.js", "1", None), ("a.js", "2", None)]), "DUPLICATE_ENTRY")

    def test_overlapping_entries_rejected(self):
        data = point_second_entry_at_first(make_zip([("a.js", "aaaa", None), ("b.js", "bbbb", None)]))
        path = self.write_archive(data)
        report = ie.inspect_archive(path, self.out)
        self.assertFalse(report["accepted"])
        self.assertTrue({"OVERLAPPING_ENTRIES", "LOCAL_CENTRAL_NAME_MISMATCH"} & self.codes(report))
        self.assertFalse(os.path.exists(self.out))

    def test_file_directory_conflict_rejected(self):
        self.assert_rejected(make_zip([("a", "x", None), ("a/b.js", "y", None)]), "PATH_CONFLICT")

    def test_crx_rejected(self):
        self.assert_rejected(b"Cr24" + b"\0" * 64, "CRX_NOT_ZIP")

    def test_not_zip_rejected(self):
        self.assert_rejected(b"definitely not a zip", "NOT_A_ZIP")

    def test_case_collision_is_warning_only(self):
        path = self.write_archive(make_zip([("A.js", "1", None), ("a.js", "2", None)]))
        report = ie.inspect_archive(path, self.out)
        self.assertTrue(report["accepted"])
        self.assertIn("CASE_COLLISION", self.codes(report))

    def test_validate_only_writes_nothing(self):
        path = self.write_archive(make_zip([("manifest.json", "{}", None)]))
        report = ie.inspect_archive(path, self.out, validate_only=True)
        self.assertTrue(report["accepted"])
        self.assertFalse(report["extracted"])
        self.assertFalse(os.path.exists(self.out))


class ExtractionTests(Workspace):
    def test_extracts_inside_out_with_hashes_and_no_exec_bit(self):
        payload = b"#!/bin/sh\necho hi\n"
        path = self.write_archive(make_zip([
            ("pkg/manifest.json", '{"manifest_version": 3, "name": "x", "version": "1"}', None),
            ("pkg/build.sh", payload, stat.S_IFREG | 0o755),
        ]))
        report = ie.inspect_archive(path, self.out)
        self.assertTrue(report["extracted"])
        target = os.path.join(self.out, "pkg", "build.sh")
        self.assertTrue(os.path.isfile(target))
        self.assertEqual(stat.S_IMODE(os.stat(target).st_mode) & 0o111, 0)
        self.assertIn("EXECUTABLE_BIT", self.codes(report))
        entry = next(e for e in report["entries"] if e["path"] == "pkg/build.sh")
        self.assertEqual(entry["sha256"], hashlib.sha256(payload).hexdigest())
        for root, _dirs, files in os.walk(self.out):
            for name in files:
                full = os.path.realpath(os.path.join(root, name))
                self.assertTrue(full.startswith(os.path.realpath(self.out) + os.sep))

    def test_output_dir_must_be_empty(self):
        os.makedirs(self.out)
        with open(os.path.join(self.out, "existing"), "w") as fh:
            fh.write("keep")
        path = self.write_archive(make_zip([("a.js", "x", None)]))
        with self.assertRaises(ie.RejectedArchive):
            ie.inspect_archive(path, self.out)
        self.assertEqual(os.listdir(self.out), ["existing"])

    def test_output_dir_symlink_refused(self):
        real = os.path.join(self.tmp, "real")
        os.makedirs(real)
        os.symlink(real, self.out)
        path = self.write_archive(make_zip([("a.js", "x", None)]))
        with self.assertRaises(ie.RejectedArchive):
            ie.inspect_archive(path, self.out)
        self.assertEqual(os.listdir(real), [])

    def test_archive_is_not_modified(self):
        data = make_zip([("manifest.json", '{"manifest_version": 3}', None)])
        path = self.write_archive(data)
        ie.inspect_archive(path, self.out)
        with open(path, "rb") as fh:
            self.assertEqual(fh.read(), data)

    def test_cli_refuses_cwd_inside_out(self):
        os.makedirs(self.out)
        path = self.write_archive(make_zip([("a.js", "x", None)]))
        previous = os.getcwd()
        os.chdir(self.out)
        try:
            self.assertEqual(ie.main([path, "--out", self.out]), 1)
        finally:
            os.chdir(previous)


FAKE_KEY = "AIza" + "SyA1234567890abcdefghijklmnopqrstuv"


class ManifestAndScanTests(Workspace):
    def build_extension(self):
        manifest = {
            "manifest_version": 3, "name": "__MSG_appName__", "default_locale": "en",
            "version": "1.2.3", "permissions": ["storage", "downloads", "tabs"],
            "host_permissions": ["https://labs.google/*"],
            "background": {"service_worker": "sw.js", "type": "module"},
            "content_scripts": [{"matches": ["https://labs.google/*"], "js": ["cs.js"],
                                 "run_at": "document_idle", "world": "ISOLATED"}],
            "action": {"default_popup": "popup.html"},
            "icons": {"48": "missing.png"},
        }
        return make_zip([
            ("pkg/manifest.json", json.dumps(manifest), None),
            ("pkg/_locales/en/messages.json", '{"appName": {"message": "Test Ext"}}', None),
            ("pkg/sw.js", "import { helper } from './lib/helper.js';\n"
                          "const api = globalThis.browser ?? chrome;\n"
                          "chrome.downloads.download({url: 'blob:x'});\n"
                          "api.storage.local.get('k');\n"
                          "chrome.runtime.onMessage.addListener(() => {});\n", None),
            ("pkg/lib/helper.js", "export function helper() { return fetch('https://api.example.com/v1/x'); }\n", None),
            ("pkg/cs.js", "document.querySelector('b').click();\n"
                          "chrome.runtime.sendMessage({a: 1});\n"
                          f"const k = '{FAKE_KEY}';\n", None),
            ("pkg/popup.html", '<html><body><script src="popup.js"></script></body></html>', None),
            ("pkg/popup.js", "chrome.storage.local.set({a: 1});\n", None),
            ("pkg/README.md", "docs", None),
            ("pkg/bad.js", b"\xff\xfe not utf8", None),
        ])

    def test_manifest_summary_and_loaded_files(self):
        report = ie.inspect_archive(self.write_archive(self.build_extension()), self.out)
        self.assertTrue(report["accepted"])
        m = report["manifest"]
        self.assertEqual(m["name"], "Test Ext")
        self.assertEqual(m["version"], "1.2.3")
        self.assertEqual(m["manifest_version"], 3)
        self.assertEqual(m["background"], {"service_worker": "sw.js", "type": "module"})
        self.assertEqual(m["api_permissions"], ["storage", "downloads", "tabs"])
        self.assertEqual(m["host_permissions"], ["https://labs.google/*"])
        self.assertFalse(m["manifest_at_archive_root"])
        for path in ("pkg/manifest.json", "pkg/sw.js", "pkg/lib/helper.js", "pkg/cs.js", "pkg/popup.html",
                     "pkg/popup.js"):
            self.assertIn(path, m["loaded_files"])
        self.assertIn("pkg/README.md", report["not_loaded_files"])
        codes = self.codes(report)
        self.assertIn("WRAPPED_PACKAGE", codes)
        self.assertIn("MISSING_REFERENCED_FILE", codes)
        self.assertIn("NOT_UTF8", codes)

    def test_api_hosts_and_patterns(self):
        report = ie.inspect_archive(self.write_archive(self.build_extension()), self.out)
        apis = report["api_usage"]
        for api in ("downloads.download", "storage.local.get", "storage.local.set",
                    "runtime.sendMessage", "runtime.onMessage"):
            self.assertIn(api, apis)
        self.assertIn("api.example.com", report["hosts"])
        self.assertIn("labs.google", report["hosts"])
        self.assertIn("SYNTHETIC_INPUT", report["risk_summary"])
        self.assertIn("api", report["sources"]["pkg/sw.js"]["api_aliases"])

    def test_secrets_are_redacted_everywhere(self):
        report = ie.inspect_archive(self.write_archive(self.build_extension()), self.out)
        self.assertIn("SECRET_LIKE_STRING", self.codes(report))
        serialized = json.dumps(report, default=ie._json_default) + ie.render_markdown(report)
        self.assertNotIn(FAKE_KEY, serialized)

    def test_remote_code_reference_flagged(self):
        data = make_zip([
            ("manifest.json", json.dumps({"manifest_version": 3, "name": "r", "version": "1",
                                          "action": {"default_popup": "p.html"}}), None),
            ("p.html", '<script src="https://cdn.example.com/x.js"></script>', None),
        ])
        report = ie.inspect_archive(self.write_archive(data), self.out)
        self.assertIn("REMOTE_CODE_REFERENCE", self.codes(report))

    def test_manifest_comments_tolerated(self):
        data, had_comments = ie.load_manifest_text('{\n // c\n "a": "http://x//y", /* b */ "b": 1}')
        self.assertEqual(data, {"a": "http://x//y", "b": 1})
        self.assertTrue(had_comments)

    def test_url_lookalike_is_not_an_api(self):
        facts = ie.scan_text("x.js", "const u = 'https://chrome.google.com/webstore';")
        self.assertEqual(facts["apis"], {})
        self.assertEqual(facts["unrecognized_namespaces"], {})


if __name__ == "__main__":
    unittest.main()
