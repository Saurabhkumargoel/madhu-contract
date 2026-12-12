# Copyright 2026 Madhu Project Contributors
# SPDX-License-Identifier: Apache-2.0

"""Unit tests for madhu-contract static gates, beta blocker, and schema constants."""

from __future__ import annotations

import pathlib
import sys
import unittest

TOOLS_DIR = pathlib.Path(__file__).resolve().parent
ROOT = TOOLS_DIR.parent
sys.path.insert(0, str(TOOLS_DIR))

import check_static_gates as gates  # noqa: E402


class ContractGatesTest(unittest.TestCase):
    def test_repo_passes_all_static_gates(self) -> None:
        errors = gates.run_all_gates(ROOT)
        self.assertEqual(errors, [], f"Unexpected gate failures: {errors}")

    def test_version_properties_locked_to_0_1_0_dev_1(self) -> None:
        props = gates.parse_version_properties(ROOT / "version.properties")
        self.assertEqual(props["MAJOR"], "0")
        self.assertEqual(props["MINOR"], "1")
        self.assertEqual(props["PATCH"], "0")
        self.assertEqual(props["DEV_BUILD"], "1")
        self.assertEqual(props["STAGE"], "dev")
        self.assertEqual(props["VERSION_CODE"], "101")
        self.assertEqual(props["BETA_UNLOCKED"], "false")

    def test_beta_blocker_rejects_major_nonzero(self) -> None:
        errs = gates.check_beta_blocker(
            {"MAJOR": "1", "MINOR": "1", "STAGE": "dev", "BETA_UNLOCKED": "true"}
        )
        self.assertTrue(any("MAJOR must be 0" in e for e in errs))

    def test_beta_blocker_rejects_minor_bump_when_locked(self) -> None:
        errs = gates.check_beta_blocker(
            {"MAJOR": "0", "MINOR": "2", "STAGE": "dev", "BETA_UNLOCKED": "false"}
        )
        self.assertTrue(any("0.1.x-dev lock active" in e for e in errs))

    def test_beta_blocker_rejects_stage_beta_when_locked(self) -> None:
        errs = gates.check_beta_blocker(
            {"MAJOR": "0", "MINOR": "1", "STAGE": "beta", "BETA_UNLOCKED": "false"}
        )
        self.assertTrue(any("0.1.x-dev lock active" in e for e in errs))

    def test_beta_blocker_allows_minor_2_beta_when_unlocked(self) -> None:
        errs = gates.check_beta_blocker(
            {"MAJOR": "0", "MINOR": "2", "STAGE": "beta", "BETA_UNLOCKED": "true"}
        )
        self.assertEqual(errs, [])

    def test_contract_schema_constants_present(self) -> None:
        contracts_dir = ROOT / "contract-api" / "src" / "main" / "kotlin" / "dev" / "madhu" / "contract"

        screen_qr = (contracts_dir / "ScreenQrContract.kt").read_text(encoding="utf-8")
        for expected in (
            "ACTION_SCAN_SCREEN_QR",
            "ACTION_SEND",
            "MAX_SAFE_BINDER_BYTES = 262_144",
            "ERROR_FLAG_SECURE",
            "EXTRA_QR_RESULTS",
        ):
            self.assertIn(expected, screen_qr)

        voice = (contracts_dir / "VoiceEngineContract.kt").read_text(encoding="utf-8")
        for expected in (
            "SAMPLE_RATE_HZ = 16_000",
            "RING_BUFFER_DURATION_SECONDS = 8",
            "RING_BUFFER_CAPACITY_BYTES = 256 * 1024",
            "CALLBACK_SESSION_PREEMPTED",
            "EXTERNAL_MADHU_STT",
            "MADHUMANGAL_FALLBACK",
            "SYSTEM_SPEECH_RECOGNIZER",
        ):
            self.assertIn(expected, voice)

        caller_auth = (contracts_dir / "CallerAuthSpec.kt").read_text(encoding="utf-8")
        self.assertIn("REQUIRES_SIGNATURE_PROTECTION_LEVEL = false", caller_auth)
        self.assertIn("TRUST_BARE_INTENT_CALLER_EXTRAS = false", caller_auth)

        db_inspector = (contracts_dir / "DbInspectorContract.kt").read_text(encoding="utf-8")
        self.assertIn("DEV_FLAVOR_ONLY = true", db_inspector)
        self.assertIn("READ_ONLY = true", db_inspector)
        self.assertIn("REDACTED_VALUE", db_inspector)

        plugin_meta = (contracts_dir / "PluginMetadataContract.kt").read_text(encoding="utf-8")
        self.assertIn("CURRENT_CONTRACT_VERSION = 1", plugin_meta)
        for cap in ("screen_tool", "text_action", "voice_engine", "db_inspector"):
            self.assertIn(cap, plugin_meta)

        ecosystem = (contracts_dir / "EcosystemPackages.kt").read_text(encoding="utf-8")
        for expected in (
            'MADHUMANGAL = "io.github.fossrevive.madhumangal"',
            'MADHUMANGAL_BETA = "io.github.fossrevive.madhumangal.beta"',
            'MADHU_QR = "io.github.fossrevive.qr"',
            'MADHU_STT = "io.github.fossrevive.stt"',
            'MADHU_ASSISTANT = "io.github.fossrevive.assistant"',
            'MADHU_DB_VIEWER = "io.github.fossrevive.dbviewer"',
            'MADHU_TOGGLES = "io.github.fossrevive.toggles"',
            'LEGACY_MADHUMANGAL = "com.madhumangal"',
            'LEGACY_MADHUMANGAL_BETA = "com.madhumangal.beta"',
            'LEGACY_MADHU_QR = "com.madhumangal.qr"',
            'LEGACY_MADHU_STT = "com.madhumangal.stt"',
            'LEGACY_MADHU_ASSISTANT = "com.madhumangal.assistant"',
            'LEGACY_MADHU_DB_VIEWER = "com.madhumangal.dbviewer"',
            'LEGACY_MADHU_TOGGLES = "com.madhumangal.toggles"',
        ):
            self.assertIn(expected, ecosystem)


if __name__ == "__main__":
    unittest.main()
