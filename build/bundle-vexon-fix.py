#!/usr/bin/env python3
"""Bundle the patched Vexon 1.0.0 jar inside the Anubis ARM64 jar.

Fabric Loader reads the parent mod's fabric.mod.json "jars" list, discovers the
nested Vexon mod (including Vexon's own nested DiscordIPC/JSON libraries), and
loads both mods from the single Anubis jar. The embedded Vexon jar is the
headless-AWT font fix from https://github.com/maltsoup/vexon-mobile-fix.

Usage:
    python3 bundle-vexon-fix.py \
        --anubis  ../Anubis-1.0-Mobile-ARM64-AnubisOnly.jar \
        --vexon   /path/to/Vexon-1.0.0-Mobile-Fix.jar \
        --out     ../Anubis-1.0-Mobile-ARM64.jar

The script verifies both input SHA-256 values before writing anything. Use
--skip-hash-check only for a locally rebuilt jar that intentionally differs
from the published inputs.
"""

import argparse
import hashlib
import io
import json
import sys
import zipfile
from pathlib import Path

ANUBIS_SHA256 = "d02000b35bbfc43e63267171ca3e38a1c023b81219a78b519b40146670822493"
VEXON_SHA256 = "2866e8a46cfe679c62d6ee727952636c19182489762e5b20a96ea72a93430024"
NESTED_PATH = "META-INF/jars/Vexon-1.0.0-Mobile-Fix.jar"
FIXED_DATE = (2024, 1, 1, 0, 0, 0)


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def read_jar(path: Path) -> dict[str, tuple[zipfile.ZipInfo, bytes]]:
    entries: dict[str, tuple[zipfile.ZipInfo, bytes]] = {}
    with zipfile.ZipFile(path) as zf:
        for info in zf.infolist():
            entries[info.filename] = (info, zf.read(info.filename))
    return entries


def check_nested_vexon(data: bytes) -> None:
    with zipfile.ZipFile(io.BytesIO(data)) as nested:
        meta = json.loads(nested.read("fabric.mod.json"))
        if meta.get("id") != "vexon" or meta.get("version") != "1.0.0":
            raise ValueError("nested jar is not Vexon 1.0.0")
        for item in meta.get("jars", []):
            if item["file"] not in nested.namelist():
                raise ValueError(f"nested Vexon jar is missing {item['file']}")
        if "com/vexon/util/render/HeadlessFontMetrics.class" not in nested.namelist():
            raise ValueError("nested Vexon jar does not contain the headless font helper")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--anubis", required=True, type=Path,
                    help="Anubis-1.0-Mobile-ARM64-AnubisOnly.jar")
    ap.add_argument("--vexon", required=True, type=Path,
                    help="Vexon-1.0.0-Mobile-Fix.jar")
    ap.add_argument("--out", required=True, type=Path,
                    help="output Anubis + Vexon jar")
    ap.add_argument("--skip-hash-check", action="store_true",
                    help="allow locally rebuilt inputs with different hashes")
    args = ap.parse_args()

    anubis_bytes = args.anubis.read_bytes()
    vexon_bytes = args.vexon.read_bytes()

    if not args.skip_hash_check:
        if sha256(anubis_bytes) != ANUBIS_SHA256:
            print(f"error: unexpected Anubis jar SHA-256: {sha256(anubis_bytes)}", file=sys.stderr)
            print(f"expected: {ANUBIS_SHA256}", file=sys.stderr)
            return 1
        if sha256(vexon_bytes) != VEXON_SHA256:
            print(f"error: unexpected Vexon fix jar SHA-256: {sha256(vexon_bytes)}", file=sys.stderr)
            print(f"expected: {VEXON_SHA256}", file=sys.stderr)
            return 1

    try:
        check_nested_vexon(vexon_bytes)
    except (KeyError, ValueError, zipfile.BadZipFile) as exc:
        print(f"error: invalid Vexon fix jar: {exc}", file=sys.stderr)
        return 1

    entries = read_jar(args.anubis)
    if "fabric.mod.json" not in entries:
        print("error: Anubis jar has no fabric.mod.json", file=sys.stderr)
        return 1
    if NESTED_PATH in entries:
        print(f"error: {NESTED_PATH} already present", file=sys.stderr)
        return 1

    meta_info, meta_raw = entries["fabric.mod.json"]
    meta = json.loads(meta_raw)
    jars = meta.setdefault("jars", [])
    if any(item.get("file") == NESTED_PATH for item in jars):
        print(f"error: fabric.mod.json already lists {NESTED_PATH}", file=sys.stderr)
        return 1
    jars.append({"file": NESTED_PATH})

    # Vexon 1.0.0 requires Fabric Loader 0.18.4. Make the bundle enforce that
    # instead of allowing the nested mod to be silently skipped on older
    # loaders. Anubis itself remains available separately without this change.
    depends = meta.setdefault("depends", {})
    depends["fabricloader"] = ">=0.18.4"
    depends["vexon"] = ">=1.0.0"

    meta_out = (json.dumps(meta, indent=2, ensure_ascii=True) + "\n").encode("utf-8")

    args.out.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(args.out, "w", allowZip64=True) as out:
        for name, (info, data) in entries.items():
            if name == "fabric.mod.json":
                data = meta_out
            if info.is_dir():
                out.writestr(info, b"")
            else:
                out.writestr(info, data)

        info = zipfile.ZipInfo(NESTED_PATH, date_time=FIXED_DATE)
        info.compress_type = zipfile.ZIP_DEFLATED
        info.external_attr = 0o644 << 16
        out.writestr(info, vexon_bytes)

    with zipfile.ZipFile(args.out) as check:
        bad = check.testzip()
        if bad is not None:
            print(f"error: corrupt entry: {bad}", file=sys.stderr)
            return 1
        parsed = json.loads(check.read("fabric.mod.json"))
        if NESTED_PATH not in [item["file"] for item in parsed["jars"]]:
            print("error: nested jar was not recorded in fabric.mod.json", file=sys.stderr)
            return 1
        if parsed["depends"].get("vexon") != ">=1.0.0":
            print("error: Vexon dependency was not recorded", file=sys.stderr)
            return 1

    print(f"built: {args.out}")
    print(f"size:  {args.out.stat().st_size} bytes")
    print(f"sha256: {sha256(args.out.read_bytes())}")
    print(f"nested: {NESTED_PATH} ({len(vexon_bytes)} bytes, sha256 {sha256(vexon_bytes)})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
