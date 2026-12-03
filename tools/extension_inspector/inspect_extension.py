#!/usr/bin/env python3
"""Go-Flow Studio - static, non-executing inspector for browser-extension ZIPs.

Phase 0 tooling. Python standard library only, so it also runs in Termux
(`pkg install python`).

What it does
  1. Validates every archive entry *before* anything is written to disk:
     path traversal, absolute / drive / UNC paths, backslashes, control
     characters, symlinks and special files, encrypted entries, unsupported
     compression, overlapping entries (non-recursive zip bombs), local/central
     name mismatches, per-file and total size limits, compression-ratio limits,
     duplicate and case-colliding names, file/directory conflicts, nested
     archives and native binaries.
  2. Extracts regular files only, only inside the designated --out directory
     (which must be new or empty), without execute permission, never
     overwriting or following links, and verifies the size, CRC and SHA-256 of
     every file written.
  3. Parses manifest.json and scans text sources with regular expressions for
     WebExtension API usage, network endpoints, risky patterns and
     secret-looking strings (always redacted).

What it never does
  - Execute, import, evaluate or load any file from the archive.
  - Modify the archive (it is opened read-only).
  - Write outside --out.

Usage (run from a directory OUTSIDE the extraction target):
  python3 -I tools/extension_inspector/inspect_extension.py \\
      input/flow-extension.zip --out work/extension-inspection/extracted \\
      --json work/extension-inspection/report.json \\
      --markdown work/extension-inspection/report.md

Exit status: 0 = inspected, 2 = archive rejected (nothing extracted),
1 = usage or I/O error.
"""

from __future__ import annotations

import argparse
import datetime as _dt
import hashlib
import html.parser
import json
import os
import posixpath
import re
import stat
import sys
import unicodedata
import urllib.parse
import zipfile

TOOL_VERSION = "1.0.0"

DEFAULT_LIMITS = {
    "max_entries": 5000,
    "max_total_uncompressed": 256 * 1024 * 1024,  # 256 MiB
    "max_file_size": 64 * 1024 * 1024,  # 64 MiB
    "max_ratio": 100.0,  # uncompressed / compressed
    "ratio_min_size": 1024 * 1024,  # ratio is only checked above 1 MiB
    "max_path_length": 400,
    "max_path_depth": 24,
}

ALLOWED_COMPRESSION = {zipfile.ZIP_STORED: "stored", zipfile.ZIP_DEFLATED: "deflate"}
NESTED_ARCHIVE_EXT = {".zip", ".crx", ".xpi", ".jar", ".apk", ".aab", ".tar",
                      ".gz", ".tgz", ".bz2", ".xz", ".7z", ".rar"}
NATIVE_BINARY_EXT = {".so", ".dll", ".exe", ".dylib", ".node", ".wasm", ".bin"}
TEXT_EXT = {".js", ".mjs", ".cjs", ".ts", ".json", ".html", ".htm", ".css",
            ".md", ".txt", ".sh", ".svg", ".xml", ".yml", ".yaml", ".map"}
CODE_EXT = {".js", ".mjs", ".cjs", ".ts", ".html", ".htm"}
MAGIC = (
    (b"\x7fELF", "ELF executable"),
    (b"MZ", "Windows PE executable"),
    (b"\xcf\xfa\xed\xfe", "Mach-O executable"),
    (b"\xfe\xed\xfa\xcf", "Mach-O executable"),
    (b"\xca\xfe\xba\xbe", "Mach-O universal binary or Java class"),
    (b"\x00asm", "WebAssembly module"),
    (b"PK\x03\x04", "ZIP archive"),
    (b"Cr24", "CRX package"),
)

KNOWN_API_NAMESPACES = {
    "action", "alarms", "bookmarks", "browserAction", "browserSettings",
    "browsingData", "captivePortal", "commands", "contentSettings",
    "contextMenus", "contextualIdentities", "cookies", "debugger",
    "declarativeContent", "declarativeNetRequest", "desktopCapture", "devtools",
    "dns", "documentScan", "dom", "downloads", "enterprise", "events",
    "extension", "extensionTypes", "fileBrowserHandler", "fileSystemProvider",
    "find", "fontSettings", "gcm", "history", "i18n", "identity", "idle",
    "input", "instanceID", "loginState", "management", "menus",
    "notifications", "offscreen", "omnibox", "pageAction", "pageCapture",
    "permissions", "pkcs11", "platformKeys", "power", "printerProvider",
    "printing", "printingMetrics", "privacy", "processes", "proxy",
    "readingList", "runtime", "scripting", "search", "sessions", "sidePanel",
    "sidebarAction", "storage", "system", "tabCapture", "tabGroups", "tabs",
    "theme", "topSites", "tts", "ttsEngine", "types", "userScripts",
    "vpnProvider", "wallpaper", "webAuthenticationProxy", "webNavigation",
    "webRequest", "windows",
}
EVENT_LISTENER_METHODS = {"addListener", "removeListener", "hasListener", "hasListeners"}

# --------------------------------------------------------------------------
# Findings
# --------------------------------------------------------------------------


class RejectedArchive(Exception):
    """Raised when an archive must not be extracted."""


def _finding(severity, code, detail, entry=None):
    item = {"severity": severity, "code": code, "detail": detail}
    if entry is not None:
        item["entry"] = entry
    return item


def _has_errors(findings):
    return any(f["severity"] == "error" for f in findings)


# --------------------------------------------------------------------------
# Stage 1: validation without extraction
# --------------------------------------------------------------------------

_CONTROL_RE = re.compile(r"[\x00-\x1f\x7f]")
_DRIVE_RE = re.compile(r"^[A-Za-z]:")


def validate_entry_name(name, limits=DEFAULT_LIMITS):
    """Validate one member name. Returns (normalized_posix_path | None, findings)."""
    findings = []
    if _CONTROL_RE.search(name):
        findings.append(_finding("error", "CONTROL_CHAR_IN_NAME",
                                 "Entry name contains control characters", repr(name)))
    if "\\" in name:
        findings.append(_finding("error", "BACKSLASH_IN_NAME",
                                 "Backslash in entry name (Windows-style path, possible traversal)", name))
    if name.startswith("/"):
        findings.append(_finding("error", "ABSOLUTE_PATH", "Absolute path", name))
    if _DRIVE_RE.match(name):
        findings.append(_finding("error", "DRIVE_PATH", "Drive-letter path", name))
    parts = [p for p in name.replace("\\", "/").split("/") if p not in ("", ".")]
    if ".." in parts:
        findings.append(_finding("error", "PATH_TRAVERSAL", "'..' path component", name))
    if len(name) > limits["max_path_length"]:
        findings.append(_finding("error", "PATH_TOO_LONG",
                                 f"Path longer than {limits['max_path_length']} characters",
                                 name[:80] + "..."))
    if len(parts) > limits["max_path_depth"]:
        findings.append(_finding("error", "PATH_TOO_DEEP",
                                 f"More than {limits['max_path_depth']} path components", name))
    if not parts:
        findings.append(_finding("error", "EMPTY_NAME", "Empty entry name", name))
    if _has_errors(findings):
        return None, findings
    return "/".join(parts), findings


def _unix_mode(info):
    return (info.external_attr >> 16) & 0xFFFF


def _entry_kind(info):
    """Return 'dir', 'file', 'symlink' or 'special'."""
    ftype = stat.S_IFMT(_unix_mode(info))
    if ftype == stat.S_IFLNK:
        return "symlink"
    if ftype and ftype not in (stat.S_IFREG, stat.S_IFDIR):
        return "special"
    if info.is_dir() or ftype == stat.S_IFDIR:
        return "dir"
    return "file"


def _check_local_headers(archive_path, infos):
    """Read local headers directly: signature, name agreement, bounds, overlap."""
    findings = []
    spans = []
    with open(archive_path, "rb") as fh:
        size = os.fstat(fh.fileno()).st_size
        for info in infos:
            fh.seek(info.header_offset)
            hdr = fh.read(30)
            if len(hdr) != 30 or hdr[:4] != b"PK\x03\x04":
                findings.append(_finding("error", "BAD_LOCAL_HEADER",
                                         "Missing or truncated local file header", info.filename))
                continue
            name_len = int.from_bytes(hdr[26:28], "little")
            extra_len = int.from_bytes(hdr[28:30], "little")
            local_name = fh.read(name_len)
            encoding = "utf-8" if info.flag_bits & 0x800 else "cp437"
            try:
                decoded = local_name.decode(encoding)
            except UnicodeDecodeError:
                decoded = None
            if decoded != info.orig_filename:
                findings.append(_finding("error", "LOCAL_CENTRAL_NAME_MISMATCH",
                                         "Local header name differs from central directory name",
                                         info.filename))
            start = info.header_offset
            end = start + 30 + name_len + extra_len + info.compress_size
            if end > size:
                findings.append(_finding("error", "TRUNCATED_ENTRY",
                                         "Entry data extends past end of archive", info.filename))
            spans.append((start, end, info.filename))
    spans.sort()
    for (_s1, e1, n1), (s2, _e2, n2) in zip(spans, spans[1:]):
        if s2 < e1:
            findings.append(_finding("error", "OVERLAPPING_ENTRIES",
                                     f"Entry data overlaps another entry ({n1})", n2))
    return findings


def _sniff_binary(head, ext):
    if ext in TEXT_EXT:
        return None
    for magic, label in MAGIC:
        if head.startswith(magic):
            return label
    return None


def validate_archive(archive_path, limits=DEFAULT_LIMITS):
    """Inspect an archive WITHOUT extracting it."""
    findings = []
    result = {"archive": {"file_name": os.path.basename(archive_path)},
              "entries": [], "findings": findings, "accepted": False}
    with open(archive_path, "rb") as fh:
        head = fh.read(4)
    if head == b"Cr24":
        findings.append(_finding("error", "CRX_NOT_ZIP",
                                 "CRX package: strip the CRX header and inspect the inner ZIP"))
        return result
    if not zipfile.is_zipfile(archive_path):
        findings.append(_finding("error", "NOT_A_ZIP", "Not a ZIP archive"))
        return result

    with zipfile.ZipFile(archive_path) as zf:
        infos = zf.infolist()
        result["archive"]["entry_count"] = len(infos)
        result["archive"]["comment_bytes"] = len(zf.comment)
        if len(infos) > limits["max_entries"]:
            findings.append(_finding("error", "TOO_MANY_ENTRIES",
                                     f"{len(infos)} entries exceeds limit {limits['max_entries']}"))
            return result
        findings.extend(_check_local_headers(archive_path, infos))
        # Never decompress anything from a structurally invalid archive.
        structurally_sound = not _has_errors(findings)

        seen, folded, file_paths, dir_paths = set(), {}, set(), set()
        total = 0
        for info in infos:
            path, name_findings = validate_entry_name(info.filename, limits)
            findings.extend(name_findings)
            kind = _entry_kind(info)
            mode = _unix_mode(info)
            ext = posixpath.splitext(path or info.filename)[1].lower()
            entry = {
                "name": info.filename,
                "path": path,
                "kind": kind,
                "size": info.file_size,
                "compressed_size": info.compress_size,
                "compression": ALLOWED_COMPRESSION.get(info.compress_type,
                                                       f"method-{info.compress_type}"),
                "crc32": f"{info.CRC:08x}",
                "unix_mode": oct(mode) if mode else None,
                "created_by": {0: "MS-DOS/FAT", 3: "Unix"}.get(info.create_system,
                                                               str(info.create_system)),
                "modified": "%04d-%02d-%02d %02d:%02d:%02d" % info.date_time,
            }
            if kind == "symlink":
                findings.append(_finding("error", "SYMLINK_ENTRY", "Symbolic link entry", info.filename))
            elif kind == "special":
                findings.append(_finding("error", "SPECIAL_FILE_ENTRY",
                                         "Device, FIFO or socket entry", info.filename))
            if info.flag_bits & 0x1:
                findings.append(_finding("error", "ENCRYPTED_ENTRY", "Encrypted entry", info.filename))
            if info.compress_type not in ALLOWED_COMPRESSION:
                findings.append(_finding("error", "UNSUPPORTED_COMPRESSION",
                                         "Browsers only load stored/deflate entries", info.filename))
            if kind == "dir" and info.file_size:
                findings.append(_finding("warning", "DIRECTORY_WITH_DATA",
                                         "Directory entry carries data", info.filename))
            if info.file_size > limits["max_file_size"]:
                findings.append(_finding("error", "FILE_TOO_LARGE",
                                         f"{info.file_size} bytes exceeds per-file limit", info.filename))
            if info.file_size and info.compress_size == 0:
                findings.append(_finding("error", "COMPRESSION_RATIO",
                                         "Non-empty entry with zero compressed size", info.filename))
            elif (info.file_size >= limits["ratio_min_size"]
                  and info.file_size / info.compress_size > limits["max_ratio"]):
                findings.append(_finding("error", "COMPRESSION_RATIO",
                                         f"Compression ratio {info.file_size / info.compress_size:.0f}:1 "
                                         f"exceeds {limits['max_ratio']:.0f}:1 (possible zip bomb)",
                                         info.filename))
            total += info.file_size
            if kind == "file" and mode & 0o111:
                findings.append(_finding("info", "EXECUTABLE_BIT",
                                         "Unix execute bit set (stripped on extraction)", info.filename))
            if ext in NESTED_ARCHIVE_EXT:
                findings.append(_finding("warning", "NESTED_ARCHIVE",
                                         "Nested archive (not extracted recursively)", info.filename))
            if ext in NATIVE_BINARY_EXT:
                findings.append(_finding("warning", "NATIVE_BINARY",
                                         "Native or WebAssembly binary by extension", info.filename))
            if (structurally_sound and kind == "file" and not _has_errors(name_findings)
                    and info.file_size and not info.flag_bits & 0x1
                    and info.compress_type in ALLOWED_COMPRESSION):
                try:
                    with zf.open(info) as src:
                        label = _sniff_binary(src.read(8), ext)
                except (zipfile.BadZipFile, OSError, RuntimeError, NotImplementedError) as exc:
                    findings.append(_finding("error", "UNREADABLE_ENTRY", str(exc), info.filename))
                    label = None
                if label:
                    findings.append(_finding("warning", "BINARY_CONTENT",
                                             f"Content looks like: {label}", info.filename))
            if path:
                if path in seen:
                    findings.append(_finding("error", "DUPLICATE_ENTRY", "Duplicate entry name", path))
                seen.add(path)
                key = unicodedata.normalize("NFC", path).casefold()
                if key in folded and folded[key] != path:
                    findings.append(_finding("warning", "CASE_COLLISION",
                                             f"Collides with '{folded[key]}' on case-insensitive storage",
                                             path))
                folded.setdefault(key, path)
                (file_paths if kind == "file" else dir_paths).add(path)
            result["entries"].append(entry)

        for path in file_paths:
            parts = path.split("/")
            for i in range(1, len(parts)):
                prefix = "/".join(parts[:i])
                if prefix in file_paths:
                    findings.append(_finding("error", "PATH_CONFLICT",
                                             f"'{prefix}' is both a file and a directory", path))
        if total > limits["max_total_uncompressed"]:
            findings.append(_finding("error", "TOTAL_SIZE",
                                     f"{total} bytes uncompressed exceeds limit"))
        result["archive"]["total_uncompressed"] = total
    result["accepted"] = not _has_errors(findings)
    return result


# --------------------------------------------------------------------------
# Stage 2: safe extraction
# --------------------------------------------------------------------------


def _assert_real_dirs(root, directory):
    """Every component from root down to directory must be a real directory."""
    rel = os.path.relpath(directory, root)
    current = root
    if rel == ".":
        return
    for part in rel.split(os.sep):
        current = os.path.join(current, part)
        if os.path.islink(current) or not os.path.isdir(current):
            raise RejectedArchive(f"Unsafe directory component: {current}")


def safe_extract(archive_path, validation, out_dir, limits=DEFAULT_LIMITS):
    """Extract regular files of a validated archive into an empty out_dir."""
    if not validation.get("accepted"):
        raise RejectedArchive("Archive failed validation; nothing extracted.")
    if os.path.lexists(out_dir):
        if os.path.islink(out_dir) or not os.path.isdir(out_dir):
            raise RejectedArchive("--out must be a real directory")
        if os.listdir(out_dir):
            raise RejectedArchive("--out must be a new or empty directory")
    else:
        os.makedirs(out_dir, mode=0o755)
    out_real = os.path.realpath(out_dir)
    by_name = {e["name"]: e for e in validation["entries"]}
    created = []
    written_total = 0
    try:
        with zipfile.ZipFile(archive_path) as zf:
            for info in zf.infolist():
                entry = by_name[info.filename]
                if entry["kind"] != "file":
                    continue
                target = os.path.join(out_real, *entry["path"].split("/"))
                if os.path.commonpath([out_real, os.path.realpath(target)]) != out_real:
                    raise RejectedArchive(f"Entry escapes output directory: {info.filename}")
                parent = os.path.dirname(target)
                os.makedirs(parent, mode=0o755, exist_ok=True)
                _assert_real_dirs(out_real, parent)
                flags = (os.O_WRONLY | os.O_CREAT | os.O_EXCL
                         | getattr(os, "O_NOFOLLOW", 0) | getattr(os, "O_BINARY", 0))
                fd = os.open(target, flags, 0o644)
                created.append(target)
                digest = hashlib.sha256()
                count = 0
                with os.fdopen(fd, "wb") as dst, zf.open(info) as src:
                    while True:
                        chunk = src.read(1 << 16)
                        if not chunk:
                            break
                        count += len(chunk)
                        written_total += len(chunk)
                        if count > info.file_size or count > limits["max_file_size"]:
                            raise RejectedArchive(f"Entry larger than declared: {info.filename}")
                        if written_total > limits["max_total_uncompressed"]:
                            raise RejectedArchive("Total extracted size limit exceeded")
                        digest.update(chunk)
                        dst.write(chunk)
                if count != info.file_size:
                    raise RejectedArchive(f"Size mismatch for {info.filename}")
                os.chmod(target, 0o644)
                entry["sha256"] = digest.hexdigest()
    except Exception:
        for path in reversed(created):
            try:
                os.remove(path)
            except OSError:
                pass
        raise
    return out_real


# --------------------------------------------------------------------------
# Stage 3: manifest analysis
# --------------------------------------------------------------------------


def strip_json_comments(text):
    """Remove // and /* */ comments outside JSON strings."""
    out, i, n = [], 0, len(text)
    in_str = False
    while i < n:
        ch = text[i]
        if in_str:
            out.append(ch)
            if ch == "\\" and i + 1 < n:
                out.append(text[i + 1])
                i += 2
                continue
            if ch == '"':
                in_str = False
            i += 1
            continue
        if ch == '"':
            in_str = True
            out.append(ch)
            i += 1
        elif text.startswith("//", i):
            j = text.find("\n", i)
            i = n if j == -1 else j
        elif text.startswith("/*", i):
            j = text.find("*/", i + 2)
            i = n if j == -1 else j + 2
        else:
            out.append(ch)
            i += 1
    return "".join(out)


def load_manifest_text(text):
    """Return (data, had_comments). Strict JSON first, then comment-tolerant."""
    text = text.lstrip("﻿")
    try:
        return json.loads(text), False
    except json.JSONDecodeError:
        return json.loads(strip_json_comments(text)), True


def locate_manifest(paths):
    candidates = sorted((p for p in paths if posixpath.basename(p) == "manifest.json"),
                        key=lambda p: (p.count("/"), p))
    return candidates[0] if candidates else None


class _PageRefParser(html.parser.HTMLParser):
    def __init__(self):
        super().__init__()
        self.refs = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "script" and attrs.get("src"):
            self.refs.append(attrs["src"])
        elif tag == "link" and attrs.get("href") and "stylesheet" in (attrs.get("rel") or ""):
            self.refs.append(attrs["href"])
        elif tag in ("iframe", "frame") and attrs.get("src"):
            self.refs.append(attrs["src"])


def _as_list(value):
    if value is None:
        return []
    return value if isinstance(value, list) else [value]


def _is_host_pattern(value):
    return isinstance(value, str) and ("://" in value or value == "<all_urls>")


def analyze_manifest(root_dir, manifest_rel, archive_paths):
    base = posixpath.dirname(manifest_rel)
    with open(os.path.join(root_dir, *manifest_rel.split("/")), encoding="utf-8") as fh:
        data, had_comments = load_manifest_text(fh.read())
    findings = []

    messages = {}
    locale = data.get("default_locale")
    if locale:
        loc_rel = posixpath.join(base, "_locales", locale, "messages.json")
        loc_path = os.path.join(root_dir, *loc_rel.split("/"))
        if os.path.isfile(loc_path):
            with open(loc_path, encoding="utf-8") as fh:
                messages = {k.lower(): v.get("message") for k, v in json.load(fh).items()}

    def resolve_msg(value):
        if isinstance(value, str):
            m = re.fullmatch(r"__MSG_(\w+)__", value)
            if m:
                return messages.get(m.group(1).lower(), value)
        return value

    mv = data.get("manifest_version")
    perms = _as_list(data.get("permissions"))
    api_perms = [p for p in perms if not _is_host_pattern(p)]
    host_perms = _as_list(data.get("host_permissions")) + [p for p in perms if _is_host_pattern(p)]
    opt = _as_list(data.get("optional_permissions"))
    background = data.get("background") or {}
    content_scripts = []
    for cs in _as_list(data.get("content_scripts")):
        content_scripts.append({k: cs.get(k) for k in (
            "matches", "exclude_matches", "include_globs", "exclude_globs", "js", "css",
            "run_at", "all_frames", "match_about_blank", "match_origin_as_fallback", "world")
            if cs.get(k) is not None})
    action_key = next((k for k in ("action", "browser_action", "page_action") if k in data), None)
    options = data.get("options_ui") or ({"page": data["options_page"]} if "options_page" in data else None)

    known_keys = {
        "manifest_version", "name", "short_name", "version", "version_name", "description",
        "author", "homepage_url", "icons", "default_locale", "permissions", "optional_permissions",
        "host_permissions", "optional_host_permissions", "background", "content_scripts",
        "web_accessible_resources", "action", "browser_action", "page_action", "options_page",
        "options_ui", "side_panel", "devtools_page", "chrome_url_overrides", "commands",
        "externally_connectable", "content_security_policy", "declarative_net_request",
        "oauth2", "key", "update_url", "minimum_chrome_version", "browser_specific_settings",
        "applications", "incognito", "storage", "sandbox", "omnibox", "offline_enabled",
        "sidebar_action", "export", "import", "cross_origin_embedder_policy",
        "cross_origin_opener_policy", "file_browser_handlers", "tts_engine", "trial_tokens",
    }
    summary = {
        "path": manifest_rel,
        "package_root": base or ".",
        "manifest_at_archive_root": base == "",
        "had_comments": had_comments,
        "name": resolve_msg(data.get("name")),
        "short_name": resolve_msg(data.get("short_name")),
        "version": data.get("version"),
        "version_name": data.get("version_name"),
        "description": resolve_msg(data.get("description")),
        "author": data.get("author"),
        "homepage_url": data.get("homepage_url"),
        "manifest_version": mv,
        "minimum_chrome_version": data.get("minimum_chrome_version"),
        "browser_specific_settings": data.get("browser_specific_settings") or data.get("applications"),
        "api_permissions": api_perms,
        "host_permissions": host_perms,
        "optional_permissions": [p for p in opt if not _is_host_pattern(p)],
        "optional_host_permissions": _as_list(data.get("optional_host_permissions"))
        + [p for p in opt if _is_host_pattern(p)],
        "background": {k: background.get(k) for k in ("service_worker", "scripts", "page", "type", "persistent")
                       if background.get(k) is not None},
        "content_scripts": content_scripts,
        "web_accessible_resources": data.get("web_accessible_resources"),
        "action_key": action_key,
        "action": data.get(action_key) if action_key else None,
        "options": options,
        "side_panel": data.get("side_panel"),
        "devtools_page": data.get("devtools_page"),
        "chrome_url_overrides": data.get("chrome_url_overrides"),
        "commands": data.get("commands"),
        "externally_connectable": data.get("externally_connectable"),
        "content_security_policy": data.get("content_security_policy"),
        "declarative_net_request": data.get("declarative_net_request"),
        "oauth2_present": "oauth2" in data,
        "key_present": "key" in data,
        "update_url": data.get("update_url"),
        "incognito": data.get("incognito"),
        "icons": data.get("icons"),
        "unrecognized_keys": sorted(k for k in data if k not in known_keys),
    }

    # Files the manifest makes the browser load.
    refs = []  # (role, path relative to package root)
    for script in _as_list(background.get("scripts")):
        refs.append(("background", script))
    if background.get("service_worker"):
        refs.append(("background", background["service_worker"]))
    if background.get("page"):
        refs.append(("background_page", background["page"]))
    for cs in content_scripts:
        for f in _as_list(cs.get("js")):
            refs.append(("content_script", f))
        for f in _as_list(cs.get("css")):
            refs.append(("content_style", f))
    action = summary["action"] or {}
    if isinstance(action, dict) and action.get("default_popup"):
        refs.append(("popup", action["default_popup"]))
    if options and options.get("page"):
        refs.append(("options", options["page"]))
    for key, role in (("devtools_page", "devtools"),):
        if data.get(key):
            refs.append((role, data[key]))
    if isinstance(data.get("side_panel"), dict) and data["side_panel"].get("default_path"):
        refs.append(("side_panel", data["side_panel"]["default_path"]))
    for page in (data.get("chrome_url_overrides") or {}).values():
        refs.append(("url_override", page))
    icon_values = list((data.get("icons") or {}).values())
    default_icon = action.get("default_icon") if isinstance(action, dict) else None
    icon_values += list(default_icon.values()) if isinstance(default_icon, dict) else _as_list(default_icon)
    for icon in icon_values:
        refs.append(("icon", icon))
    war_patterns = []
    for item in _as_list(data.get("web_accessible_resources")):
        war_patterns += _as_list(item.get("resources")) if isinstance(item, dict) else [item]

    archive_set = set(archive_paths)

    def to_archive(rel, relative_to=None):
        rel = rel.split("?")[0].split("#")[0]
        if relative_to is not None and not rel.startswith("/"):
            joined = posixpath.normpath(posixpath.join(relative_to, rel))
        else:
            joined = posixpath.normpath(posixpath.join(base, rel.lstrip("/")))
        return joined

    loaded = {manifest_rel: {"manifest"}}  # archive path -> set(roles)
    queue = []
    for role, rel in refs:
        if re.match(r"^[a-z]+://", rel):
            findings.append(_finding("error", "REMOTE_RESOURCE_IN_MANIFEST",
                                     f"{role} references remote resource", rel))
            continue
        path = to_archive(rel)
        if path not in archive_set:
            findings.append(_finding("warning", "MISSING_REFERENCED_FILE",
                                     f"{role} file not found in archive", path))
            continue
        loaded.setdefault(path, set()).add(role)
        queue.append(path)

    # Follow HTML pages and static ES imports / importScripts from loaded code.
    import_re = re.compile(
        r"""(?:\bimport\s+(?:[\w*{}\s,$]+\s+from\s+)?|\bexport\s+[\w*{}\s,$]+\s+from\s+|\bimport\s*\(\s*)['"]([^'"]+)['"]""")
    import_scripts_re = re.compile(r"\bimportScripts\s*\(([^)]*)\)")
    visited = set()
    while queue:
        path = queue.pop()
        if path in visited:
            continue
        visited.add(path)
        file_path = os.path.join(root_dir, *path.split("/"))
        ext = posixpath.splitext(path)[1].lower()
        try:
            with open(file_path, encoding="utf-8", errors="replace") as fh:
                text = fh.read()
        except OSError:
            continue
        here = posixpath.dirname(path)
        found = []
        if ext in (".html", ".htm"):
            parser = _PageRefParser()
            parser.feed(text)
            found = parser.refs
        elif ext in (".js", ".mjs", ".cjs"):
            found = import_re.findall(text)
            for args in import_scripts_re.findall(text):
                found += re.findall(r"""['"]([^'"]+)['"]""", args)
        for ref in found:
            if re.match(r"^[a-z]+://", ref) or ref.startswith("//"):
                findings.append(_finding("error", "REMOTE_CODE_REFERENCE",
                                         "Loads code or styles from a remote URL", f"{path} -> {ref}"))
                continue
            if not ref.startswith((".", "/")) and ext in (".js", ".mjs", ".cjs"):
                continue  # bare module specifier, not loadable in an extension
            target = to_archive(ref, here)
            if target in archive_set:
                loaded.setdefault(target, set()).add(f"referenced by {path}")
                queue.append(target)
            else:
                findings.append(_finding("warning", "MISSING_REFERENCED_FILE",
                                         "Referenced file not found in archive", f"{path} -> {ref}"))

    summary["loaded_files"] = {p: sorted(r) for p, r in sorted(loaded.items())}
    summary["web_accessible_patterns"] = war_patterns
    return summary, findings


# --------------------------------------------------------------------------
# Stage 4: source scanning
# --------------------------------------------------------------------------

API_RE = re.compile(
    r"(?<![\w$./:-])(chrome|browser)\s*\??\.\s*([A-Za-z_$][\w$]*)"
    r"(?:\s*\??\.\s*([A-Za-z_$][\w$]*))?(?:\s*\??\.\s*([A-Za-z_$][\w$]*))?")
ALIAS_RE = re.compile(
    r"\b(?:const|let|var)\s+([A-Za-z_$][\w$]*)\s*=\s*\(?\s*(?:(?:globalThis|window|self)\s*\.\s*)?"
    r"(?:browser|chrome)\b(?!\s*\??\.)")
URL_RE = re.compile(r"(?:https?|wss?)://[^\s'\"`<>()\\\[\]{}|^,;]+", re.IGNORECASE)
MATCH_PATTERN_RE = re.compile(r"\*://[^\s'\"`<>()\\\[\]{}|^,;]+")

NETWORK_PATTERNS = {
    "fetch": r"\bfetch\s*\(",
    "XMLHttpRequest": r"\bXMLHttpRequest\b",
    "WebSocket": r"\bnew\s+WebSocket\s*\(",
    "EventSource": r"\bnew\s+EventSource\s*\(",
    "sendBeacon": r"\bsendBeacon\s*\(",
    "importScripts": r"\bimportScripts\s*\(",
    "dynamic import()": r"\bimport\s*\(",
    "Worker": r"\bnew\s+(?:Shared)?Worker\s*\(",
}

RISK_PATTERNS = [
    ("DYNAMIC_CODE_EVAL", "high", r"(?<![\w$.])eval\s*\(", "eval() executes strings as code"),
    ("DYNAMIC_CODE_FUNCTION", "high", r"\bnew\s+Function\s*\(", "Function constructor executes strings"),
    ("STRING_TIMER", "medium", r"\bset(?:Timeout|Interval)\s*\(\s*['\"`]", "Timer with a string body"),
    ("SCRIPT_ELEMENT", "medium", r"createElement\s*\(\s*['\"]script['\"]\s*\)", "Creates <script> elements"),
    ("DOCUMENT_WRITE", "medium", r"\bdocument\.write(?:ln)?\s*\(", "document.write sink"),
    ("HTML_SINK", "low", r"\.(?:inner|outer)HTML\s*\+?=(?!=)|insertAdjacentHTML\s*\(", "HTML injection sink"),
    ("COOKIE_ACCESS", "high", r"\bdocument\.cookie\b", "Reads or writes page cookies"),
    ("AUTH_TOKEN_TERMS", "high",
     r"(?i)\b(?:authorization|bearer\s|access_?token|id_?token|refresh_?token|oauth2?|ya29\.)",
     "Mentions auth headers or tokens (check context)"),
    ("NETWORK_MONKEY_PATCH", "high",
     r"\b(?:window|globalThis|self)\s*\.\s*fetch\s*=(?!=)|XMLHttpRequest\.prototype\.\w+\s*=(?!=)",
     "Overrides page networking (request/response interception)"),
    ("WEB_STORAGE", "low", r"\b(?:localStorage|sessionStorage)\b", "Uses web storage"),
    ("INDEXED_DB", "low", r"\bindexedDB\b", "Uses IndexedDB"),
    ("CLIPBOARD", "medium", r"\bnavigator\.clipboard\b|execCommand\s*\(\s*['\"](?:copy|paste)",
     "Clipboard access"),
    ("WINDOW_MESSAGING", "low", r"\.postMessage\s*\(|addEventListener\s*\(\s*['\"]message['\"]",
     "window.postMessage channel"),
    ("SYNTHETIC_INPUT", "info",
     r"\bdispatchEvent\s*\(|new\s+(?:Mouse|Keyboard|Input|Pointer|Clipboard|Drag)Event\s*\(|\.click\s*\(\s*\)",
     "Synthesizes user input on the page"),
    ("FILE_INPUT", "info", r"\bnew\s+DataTransfer\s*\(|\.files\s*=(?!=)|\bnew\s+File\s*\(",
     "Builds File objects / sets file inputs"),
    ("BLOB_URL", "info", r"URL\.createObjectURL\s*\(", "Creates blob: URLs"),
    ("OBFUSCATION_HEX_IDENT", "high", r"\b_0x[0-9a-fA-F]{4,}\b", "Obfuscator-style identifiers"),
    ("CHAR_CODE_DECODING", "medium", r"String\.fromCharCode\s*\(\s*(?:\d+\s*,\s*){8,}",
     "Long character-code strings"),
    ("BASE64_DECODE", "low", r"\batob\s*\(", "Base64 decoding"),
    ("TELEMETRY_TERMS", "medium",
     r"(?i)\b(?:google-analytics|googletagmanager|gtag\s*\(|mixpanel|segment\.io|sentry|amplitude|posthog|telemetry)\b",
     "Analytics / telemetry"),
    ("LICENSING_TERMS", "info",
     r"(?i)\b(?:licen[cs]e[\w-]*|activation|subscription|paywall|trial|credits?|quota)\b",
     "Licensing / credit vocabulary (context only)"),
]

SECRET_PATTERNS = [
    ("GOOGLE_API_KEY", r"\bAIza[0-9A-Za-z\-_]{35}\b"),
    ("OPENAI_STYLE_KEY", r"\bsk-(?:proj-|ant-)?[A-Za-z0-9_\-]{20,}\b"),
    ("JWT", r"\beyJ[A-Za-z0-9_\-]{8,}\.[A-Za-z0-9_\-]{8,}\.[A-Za-z0-9_\-]{8,}"),
    ("GITHUB_TOKEN", r"\bgh[pousr]_[A-Za-z0-9]{30,}\b"),
    ("PRIVATE_KEY", r"-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----"),
    ("GOOGLE_OAUTH_CLIENT_ID", r"\b\d{6,}-[0-9a-z]{20,}\.apps\.googleusercontent\.com\b"),
    ("AWS_ACCESS_KEY", r"\bAKIA[0-9A-Z]{16}\b"),
    ("SLACK_TOKEN", r"\bxox[baprs]-[A-Za-z0-9-]{10,}"),
    ("ASSIGNED_SECRET",
     r"(?i)\b(?:api[_-]?key|secret|password|passwd|client[_-]?secret)\b\s*[:=]\s*['\"][^'\"\s]{8,}['\"]"),
]

_COMPILED_RISKS = [(c, s, re.compile(p), d) for c, s, p, d in RISK_PATTERNS]
_COMPILED_SECRETS = [(c, re.compile(p)) for c, p in SECRET_PATTERNS]
_COMPILED_NETWORK = {k: re.compile(v) for k, v in NETWORK_PATTERNS.items()}


def redact(value):
    value = str(value)
    return f"{value[:4]}... (redacted, {len(value)} chars)"


def _api_id(ns, member, sub):
    if member is None:
        return ns
    if ns == "storage" and member in ("local", "sync", "session", "managed"):
        if sub and sub not in EVENT_LISTENER_METHODS:
            return f"storage.{member}.{sub}"
        return f"storage.{member}"
    return f"{ns}.{member}"


def _line_of(text, index, line_starts):
    lo, hi = 0, len(line_starts) - 1
    while lo < hi:
        mid = (lo + hi + 1) // 2
        if line_starts[mid] <= index:
            lo = mid
        else:
            hi = mid - 1
    return lo + 1


def scan_text(rel_path, text):
    """Scan one text file. Returns a dict of facts (secrets always redacted)."""
    line_starts = [0] + [m.end() for m in re.finditer(r"\n", text)]
    lines = text.split("\n")
    max_line = max((len(line) for line in lines), default=0)
    facts = {"apis": {}, "unrecognized_namespaces": {}, "network": {}, "urls": {},
             "risks": {}, "secrets": [], "metrics": {
                 "bytes": len(text.encode("utf-8")), "lines": len(lines), "max_line_length": max_line,
                 "likely_minified": max_line > 2000 or (len(text) / max(len(lines), 1)) > 250}}

    def add(bucket, key, index):
        bucket.setdefault(key, []).append(_line_of(text, index, line_starts))

    namespaces = {"chrome", "browser"}
    for m in ALIAS_RE.finditer(text):
        namespaces.add(m.group(1))
    for m in API_RE.finditer(text):
        ns, member, sub = m.group(2), m.group(3), m.group(4)
        if ns in KNOWN_API_NAMESPACES:
            add(facts["apis"], _api_id(ns, member, sub), m.start())
        else:
            add(facts["unrecognized_namespaces"], f"{m.group(1)}.{ns}", m.start())
    aliases = namespaces - {"chrome", "browser"}
    if aliases:
        alias_re = re.compile(
            r"(?<![\w$.])(" + "|".join(re.escape(a) for a in sorted(aliases)) + r")\s*\??\.\s*([A-Za-z_$][\w$]*)"
            r"(?:\s*\??\.\s*([A-Za-z_$][\w$]*))?(?:\s*\??\.\s*([A-Za-z_$][\w$]*))?")
        for m in alias_re.finditer(text):
            ns, member, sub = m.group(2), m.group(3), m.group(4)
            if ns in KNOWN_API_NAMESPACES:
                add(facts["apis"], _api_id(ns, member, sub), m.start())
    facts["api_aliases"] = sorted(aliases)

    for label, rx in _COMPILED_NETWORK.items():
        for m in rx.finditer(text):
            add(facts["network"], label, m.start())
    for rx in (URL_RE, MATCH_PATTERN_RE):
        for m in rx.finditer(text):
            url = m.group(0).rstrip(".'\"")
            add(facts["urls"], url, m.start())
    for code, severity, rx, desc in _COMPILED_RISKS:
        for m in rx.finditer(text):
            facts["risks"].setdefault(code, {"severity": severity, "description": desc, "lines": []})
            facts["risks"][code]["lines"].append(_line_of(text, m.start(), line_starts))
    for code, rx in _COMPILED_SECRETS:
        for m in rx.finditer(text):
            facts["secrets"].append({"kind": code, "line": _line_of(text, m.start(), line_starts),
                                     "value": redact(m.group(0))})
    return facts


def host_of(url):
    candidate = url.replace("*://", "https://", 1) if url.startswith("*://") else url
    try:
        netloc = urllib.parse.urlsplit(candidate).hostname or ""
    except ValueError:
        return ""
    return netloc.lower()


# --------------------------------------------------------------------------
# Orchestration and reporting
# --------------------------------------------------------------------------


def _file_digests(path):
    digests = {"sha256": hashlib.sha256(), "sha1": hashlib.sha1(), "md5": hashlib.md5()}
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 16), b""):
            for d in digests.values():
                d.update(chunk)
    return {k: v.hexdigest() for k, v in digests.items()}


def inspect_archive(archive_path, out_dir, limits=DEFAULT_LIMITS, validate_only=False):
    report = {
        "tool": {"name": "go-flow-studio extension inspector", "version": TOOL_VERSION},
        "inspected_at_utc": _dt.datetime.now(_dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "executed_archive_code": False,
    }
    validation = validate_archive(archive_path, limits)
    validation["archive"].update(_file_digests(archive_path))
    validation["archive"]["size_bytes"] = os.path.getsize(archive_path)
    report.update(validation)
    if not validation["accepted"] or validate_only:
        report["extracted"] = False
        return report

    root = safe_extract(archive_path, validation, out_dir, limits)
    report["extracted"] = True
    report["extraction_dir"] = root
    file_paths = [e["path"] for e in validation["entries"] if e["kind"] == "file"]

    manifest_rel = locate_manifest(file_paths)
    if manifest_rel is None:
        report["findings"].append(_finding("error", "NO_MANIFEST", "manifest.json not found"))
        report["manifest"] = None
    else:
        try:
            manifest, mfindings = analyze_manifest(root, manifest_rel, file_paths)
            report["manifest"] = manifest
            report["findings"].extend(mfindings)
            if not manifest["manifest_at_archive_root"]:
                report["findings"].append(_finding(
                    "info", "WRAPPED_PACKAGE",
                    "manifest.json is inside a folder; Firefox/GeckoView XPIs need it at the archive root",
                    manifest_rel))
        except (ValueError, OSError) as exc:
            report["findings"].append(_finding("error", "MANIFEST_UNPARSEABLE", str(exc), manifest_rel))
            report["manifest"] = None

    sources = {}
    for entry in validation["entries"]:
        if entry["kind"] != "file":
            continue
        ext = posixpath.splitext(entry["path"])[1].lower()
        if ext not in TEXT_EXT:
            continue
        with open(os.path.join(root, *entry["path"].split("/")), "rb") as fh:
            raw = fh.read()
        try:
            text = raw.decode("utf-8")
        except UnicodeDecodeError:
            report["findings"].append(_finding("warning", "NOT_UTF8",
                                               "Not valid UTF-8 (Chrome refuses non-UTF-8 scripts)",
                                               entry["path"]))
            text = raw.decode("utf-8", errors="replace")
        if ext in CODE_EXT or ext == ".json":
            sources[entry["path"]] = scan_text(entry["path"], text)
    report["sources"] = sources

    loaded = (report.get("manifest") or {}).get("loaded_files", {})
    api_index, host_index, risk_index = {}, {}, {}
    for path, facts in sources.items():
        for api, lines in facts["apis"].items():
            api_index.setdefault(api, {})[path] = len(lines)
        for url in facts["urls"]:
            host = host_of(url)
            if host:
                host_index.setdefault(host, set()).add(path)
        for code, info in facts["risks"].items():
            risk_index.setdefault(code, {"severity": info["severity"], "description": info["description"],
                                         "files": {}})["files"][path] = len(info["lines"])
        for secret in facts["secrets"]:
            report["findings"].append(_finding("warning", "SECRET_LIKE_STRING",
                                               f"{secret['kind']} at line {secret['line']}: {secret['value']}",
                                               path))
    report["api_usage"] = {
        api: {"files": files, "in_loaded_files": sorted(f for f in files if f in loaded)}
        for api, files in sorted(api_index.items())}
    report["hosts"] = {h: sorted(p) for h, p in sorted(host_index.items())}
    report["risk_summary"] = dict(sorted(risk_index.items()))
    report["not_loaded_files"] = sorted(p for p in file_paths if p not in loaded)
    return report


def render_markdown(report):
    out = []
    a = report["archive"]
    out.append("# Extension static inspection (generated)\n")
    out.append(f"- Tool: {report['tool']['name']} {report['tool']['version']}")
    out.append(f"- Inspected (UTC): {report['inspected_at_utc']}")
    out.append("- Archive code executed: **no**")
    out.append(f"- Archive: `{a.get('file_name')}` — {a.get('size_bytes')} bytes, "
               f"{a.get('entry_count')} entries, {a.get('total_uncompressed')} bytes uncompressed")
    out.append(f"- SHA-256: `{a.get('sha256')}`")
    out.append(f"- Accepted for extraction: **{report['accepted']}**\n")

    out.append("## Findings\n")
    if report["findings"]:
        out.append("| Severity | Code | Entry | Detail |\n|---|---|---|---|")
        order = {"error": 0, "warning": 1, "info": 2}
        for f in sorted(report["findings"], key=lambda f: (order.get(f["severity"], 3), f["code"])):
            out.append(f"| {f['severity']} | {f['code']} | `{f.get('entry', '')}` | {f['detail']} |")
    else:
        out.append("None.")
    out.append("")

    m = report.get("manifest")
    if m:
        out.append("## Manifest\n")
        for key in ("name", "version", "manifest_version", "description", "package_root",
                    "manifest_at_archive_root", "minimum_chrome_version", "browser_specific_settings",
                    "api_permissions", "host_permissions", "optional_permissions",
                    "optional_host_permissions", "background", "action_key", "options", "side_panel",
                    "externally_connectable", "content_security_policy", "oauth2_present",
                    "key_present", "update_url", "unrecognized_keys"):
            out.append(f"- **{key}**: `{json.dumps(m.get(key), ensure_ascii=False)}`")
        out.append("\n### Content scripts\n")
        for i, cs in enumerate(m.get("content_scripts") or [], 1):
            out.append(f"{i}. `{json.dumps(cs, ensure_ascii=False)}`")
        out.append("\n### Files loaded at runtime\n")
        for path, roles in (m.get("loaded_files") or {}).items():
            out.append(f"- `{path}` — {', '.join(roles)}")
        out.append("")

    if report.get("api_usage"):
        out.append("## Extension API usage (static, regex-based)\n")
        out.append("| API | Files (occurrences) | In loaded files |\n|---|---|---|")
        for api, info in report["api_usage"].items():
            files = ", ".join(f"`{p}` ({n})" for p, n in sorted(info["files"].items()))
            out.append(f"| `{api}` | {files} | {'yes' if info['in_loaded_files'] else 'no'} |")
        out.append("")
    if report.get("hosts"):
        out.append("## Hosts referenced\n")
        for host, files in report["hosts"].items():
            out.append(f"- `{host}` — {', '.join(f'`{p}`' for p in files)}")
        out.append("")
    if report.get("risk_summary"):
        out.append("## Pattern summary\n")
        out.append("| Code | Severity | Meaning | Files (occurrences) |\n|---|---|---|---|")
        for code, info in report["risk_summary"].items():
            files = ", ".join(f"`{p}` ({n})" for p, n in sorted(info["files"].items()))
            out.append(f"| {code} | {info['severity']} | {info['description']} | {files} |")
        out.append("")
    if report.get("entries"):
        out.append("## Inventory\n")
        out.append("| Path | Kind | Size | SHA-256 (first 16) |\n|---|---|---|---|")
        for e in report["entries"]:
            out.append(f"| `{e.get('path') or e['name']}` | {e['kind']} | {e['size']} | "
                       f"`{(e.get('sha256') or '')[:16]}` |")
        out.append("")
    if report.get("not_loaded_files"):
        out.append("## Files not referenced by the manifest\n")
        out.append(", ".join(f"`{p}`" for p in report["not_loaded_files"]))
        out.append("")
    return "\n".join(out)


def _json_default(obj):
    if isinstance(obj, set):
        return sorted(obj)
    raise TypeError(f"Not serializable: {type(obj)}")


def main(argv=None):
    parser = argparse.ArgumentParser(description="Static, non-executing browser-extension ZIP inspector.")
    parser.add_argument("archive", help="Path to the extension .zip (opened read-only)")
    parser.add_argument("--out", required=True, help="New or empty directory to extract into")
    parser.add_argument("--json", help="Write the full JSON report here")
    parser.add_argument("--markdown", help="Write a Markdown summary here")
    parser.add_argument("--validate-only", action="store_true", help="Validate without extracting")
    args = parser.parse_args(argv)

    archive = os.path.realpath(args.archive)
    out = os.path.realpath(args.out)
    cwd = os.path.realpath(os.getcwd())
    if cwd == out or cwd.startswith(out + os.sep):
        print("Refusing to run with the working directory inside --out.", file=sys.stderr)
        return 1
    if not os.path.isfile(archive):
        print(f"Archive not found: {args.archive}", file=sys.stderr)
        return 1
    try:
        report = inspect_archive(archive, out, validate_only=args.validate_only)
    except RejectedArchive as exc:
        print(f"REJECTED: {exc}", file=sys.stderr)
        return 2
    if args.json:
        with open(args.json, "w", encoding="utf-8") as fh:
            json.dump(report, fh, indent=2, ensure_ascii=False, default=_json_default)
    if args.markdown:
        with open(args.markdown, "w", encoding="utf-8") as fh:
            fh.write(render_markdown(report))
    errors = [f for f in report["findings"] if f["severity"] == "error"]
    warnings = [f for f in report["findings"] if f["severity"] == "warning"]
    status = "ACCEPTED" if report["accepted"] else "REJECTED (nothing extracted)"
    print(f"{status}: {report['archive'].get('entry_count')} entries, sha256 {report['archive']['sha256']}")
    print(f"errors={len(errors)} warnings={len(warnings)} extracted={report.get('extracted')}")
    for f in errors:
        print(f"  ERROR {f['code']}: {f.get('entry', '')} {f['detail']}")
    return 0 if report["accepted"] else 2


if __name__ == "__main__":
    sys.exit(main())
