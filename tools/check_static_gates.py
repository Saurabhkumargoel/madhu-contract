# Copyright 2026 Madhu Project Contributors
# SPDX-License-Identifier: Apache-2.0

"""Static quality, license, beta-blocker, and contract completeness gates."""

from __future__ import annotations

import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
MAX_LINES = 400

SOURCE_EXTENSIONS = {".kt", ".aidl", ".py", ".kts", ".xml", ".md", ".yml", ".yaml"}
IGNORED_DIRS = {".git", ".shared", ".gradle", "build", "__pycache__", ".pytest_cache", ".idea"}

REQUIRED_FILES = [
    "LICENSE",
    "PROTOCOL.md",
    "version.properties",
    "settings.gradle.kts",
    "build.gradle.kts",
    "contract-api/build.gradle.kts",
    "contract-api/src/main/aidl/dev/madhu/contract/IMadhuVoiceService.aidl",
    "contract-api/src/main/aidl/dev/madhu/contract/IMadhuVoiceCallback.aidl",
    "contract-api/src/main/aidl/dev/madhu/contract/IAgentDispatch.aidl",
    "contract-api/src/main/kotlin/dev/madhu/contract/ScreenQrContract.kt",
    "contract-api/src/main/kotlin/dev/madhu/contract/VoiceEngineContract.kt",
    "contract-api/src/main/kotlin/dev/madhu/contract/CallerAuthSpec.kt",
    "contract-api/src/main/kotlin/dev/madhu/contract/DbInspectorContract.kt",
    "contract-api/src/main/kotlin/dev/madhu/contract/EcosystemPackages.kt",
    "contract-api/src/main/kotlin/dev/madhu/contract/PluginMetadataContract.kt",
    "examples/third-party-plugin-template/AndroidManifest.xml",
    "examples/third-party-plugin-template/MadhuIntegrationExample.kt",
]

FORBIDDEN_SDK_PREFIXES = (
    "com.google.android." + "gms",
    "com.google." + "firebase",
    "com.huawei." + "hms",
    "com.amazon." + "device",
    "com.facebook." + "ads",
    "com." + "appsflyer",
    "com.adjust." + "sdk",
)


def parse_version_properties(path: pathlib.Path) -> dict[str, str]:
    props: dict[str, str] = {}
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        props[key.strip()] = value.strip()
    return props


def check_beta_blocker(props: dict[str, str]) -> list[str]:
    """Fail if MAJOR != 0 OR (BETA_UNLOCKED != true and (MINOR != 1 or STAGE != dev))."""
    errors: list[str] = []
    major = props.get("MAJOR")
    minor = props.get("MINOR")
    stage = props.get("STAGE")
    beta_unlocked = props.get("BETA_UNLOCKED", "").lower()

    if major != "0":
        errors.append(f"Beta blocker: MAJOR must be 0, got {major!r}")
    if beta_unlocked != "true" and (minor != "1" or stage != "dev"):
        errors.append(
            "Beta blocker: 0.1.x-dev lock active (BETA_UNLOCKED != true); "
            f"requires MINOR='1' and STAGE='dev', got MINOR={minor!r}, STAGE={stage!r}"
        )
    return errors


def iter_source_files(root: pathlib.Path) -> list[pathlib.Path]:
    files: list[pathlib.Path] = []
    for path in root.rglob("*"):
        if not path.is_file():
            continue
        if any(part in IGNORED_DIRS for part in path.relative_to(root).parts):
            continue
        if path.suffix in SOURCE_EXTENSIONS:
            files.append(path)
    return sorted(files)


def run_all_gates(root: pathlib.Path = ROOT) -> list[str]:
    errors: list[str] = []

    # 1. Required files + Apache-2.0 LICENSE
    for rel in REQUIRED_FILES:
        if not (root / rel).is_file():
            errors.append(f"Missing required file: {rel}")

    license_path = root / "LICENSE"
    if license_path.is_file():
        license_text = license_path.read_text(encoding="utf-8")
        if "Apache License" not in license_text or "Version 2.0" not in license_text:
            errors.append("LICENSE must be Apache-2.0")

    # 2. Mechanical 0.1.x-dev beta blocker
    version_path = root / "version.properties"
    if version_path.is_file():
        props = parse_version_properties(version_path)
        errors.extend(check_beta_blocker(props))

    # 3. Line-count limit & zero proprietary SDK strings
    for path in iter_source_files(root):
        rel = path.relative_to(root).as_posix()
        text = path.read_text(encoding="utf-8")
        line_count = len(text.splitlines())
        if line_count > MAX_LINES:
            errors.append(f"File exceeds {MAX_LINES} lines ({line_count}): {rel}")
        for forbidden in FORBIDDEN_SDK_PREFIXES:
            if forbidden in text:
                errors.append(f"Proprietary SDK reference {forbidden!r} found in {rel}")

    return errors


def main() -> int:
    errors = run_all_gates(ROOT)
    if errors:
        for err in errors:
            print(f"FAIL: {err}", file=sys.stderr)
        return 1
    print("OK: All madhu-contract static gates passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
