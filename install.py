#!/usr/bin/env python3
"""Restore the exact MineModPack files in a Minecraft / NeoForge instance."""

import argparse
import hashlib
import json
import shutil
import sys
import tempfile
from pathlib import Path
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parent
USER_AGENT = "MineModPack-installer/1.0"


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha512").hexdigest()


def matches(path, entry):
    return (
        path.is_file()
        and path.stat().st_size == entry["size"]
        and digest(path) == entry["sha512"]
    )


def safe_filename(name):
    if not name.endswith(".jar") or "/" in name or "\\" in name or ":" in name:
        raise ValueError(f"Invalid mod filename in lock file: {name}")
    return name


def restore_jar(target, entry):
    # Write next to the target and replace only after checking the complete file.
    with tempfile.NamedTemporaryFile(dir=target.parent, delete=False) as stream:
        temporary = Path(stream.name)
    try:
        if "local" in entry:
            bundled = ROOT / entry["local"]
            shutil.copyfile(bundled, temporary)
            if not matches(temporary, entry):
                raise ValueError("Bundled JAR does not match the lock file.")
        else:
            errors = []
            for url in entry["urls"]:
                if not url.startswith("https://"):
                    raise ValueError(f"Non-HTTPS URL in lock file: {url}")
                try:
                    request = Request(url, headers={"User-Agent": USER_AGENT})
                    with urlopen(request, timeout=60) as response, temporary.open("wb") as stream:
                        shutil.copyfileobj(response, stream)
                    if not matches(temporary, entry):
                        raise ValueError("Download does not match its recorded size and SHA-512.")
                except (OSError, ValueError) as error:
                    errors.append(str(error))
                else:
                    break
            else:
                raise ValueError(f"{'; '.join(errors)}. Source: {entry['source']}")
        temporary.replace(target)
    finally:
        temporary.unlink(missing_ok=True)


def copy_config(instance, overwrite):
    for folder in ("config", "defaultconfigs"):
        source_folder = ROOT / folder
        if not source_folder.exists():
            continue
        for source in sorted(source_folder.rglob("*")):
            if not source.is_file():
                continue
            destination = instance / source.relative_to(ROOT)
            if destination.exists() and not overwrite:
                continue
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(source, destination)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("instance", type=Path, help="Game directory for a NeoForge profile")
    parser.add_argument("--verify", action="store_true", help="Read only: check installed JARs")
    parser.add_argument("--overwrite", action="store_true", help="Replace edited config files and mismatched named JARs")
    args = parser.parse_args()
    manifest = json.loads((ROOT / "pack.lock.json").read_text(encoding="utf-8"))
    instance = args.instance.expanduser().resolve()
    mods = instance / "mods"
    if not args.verify:
        mods.mkdir(parents=True, exist_ok=True)

    expected = {safe_filename(entry["filename"]): entry for entry in manifest["mods"]}
    failures = []
    for filename, entry in expected.items():
        target = mods / filename
        if matches(target, entry):
            continue
        if args.verify:
            failures.append(f"{filename}: missing or different")
        elif target.exists() and not args.overwrite:
            failures.append(f"{filename}: existing file differs; use a clean instance or --overwrite")
        else:
            print(f"Restoring {filename}", flush=True)
            try:
                restore_jar(target, entry)
            except (OSError, ValueError) as error:
                failures.append(f"{filename}: {error}")

    extras = sorted(path.name for path in mods.glob("*.jar") if path.name not in expected)
    if extras:
        failures.append("Unexpected JARs in the instance: " + ", ".join(extras))
    if failures:
        print("\n".join(failures), file=sys.stderr)
        return 1
    if not args.verify:
        copy_config(instance, args.overwrite)
    print(f"Verified {len(expected)} JARs in {mods}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
