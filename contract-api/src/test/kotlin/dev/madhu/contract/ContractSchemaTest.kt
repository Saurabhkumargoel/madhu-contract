/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContractSchemaTest {

    @Test
    fun `screen qr contract builds pipe uri and parses results`() {
        val uri = ScreenQrContract.buildPipeUri("com.example.app", "frame-42")
        assertEquals("content://com.example.app.madhu.qr.pipe/frame/frame-42", uri)

        val spec = ScreenQrContract.buildSendImageSpec(uri)
        assertEquals(ScreenQrContract.ACTION_SEND, spec.action)
        assertEquals(ScreenQrContract.MIME_TYPE_PNG, spec.mimeType)
        assertEquals(ScreenQrContract.FLAG_GRANT_READ_URI_PERMISSION, spec.flags)

        val parsed = ScreenQrContract.parseResults(
            mapOf(
                ScreenQrContract.EXTRA_QR_RESULTS to listOf(
                    mapOf(
                        "payload" to "https://madhu.dev",
                        "format" to "QR_CODE",
                        "bounds" to mapOf("left" to 10, "top" to 20, "right" to 110, "bottom" to 120),
                        "errorCode" to ScreenQrContract.ERROR_NONE,
                    ),
                ),
            ),
        )
        assertEquals(1, parsed.size)
        assertEquals("https://madhu.dev", parsed[0].payload)
        assertEquals(110, parsed[0].bounds?.right)
    }

    @Test
    fun `voice engine ring buffer and deterministic lookup priority`() {
        val ring = VoiceEngineContract.PcmRingBuffer(capacityBytes = 16)
        ring.writeNonBlocking(ByteArray(10) { 1 })
        ring.writeNonBlocking(ByteArray(10) { 2 })
        val snap = ring.snapshot()
        assertEquals(16, snap.size)
        assertEquals(1.toByte(), snap[0])
        assertEquals(2.toByte(), snap[15])

        val order = VoiceEngineContract.resolveEngineOrder(setOf("dev.madhu.mangal"))
        assertEquals(
            listOf(
                VoiceEngineContract.VoiceEngineTier.MADHUMANGAL_FALLBACK,
                VoiceEngineContract.VoiceEngineTier.SYSTEM_SPEECH_RECOGNIZER,
            ),
            order,
        )
        val canonicalOrder = VoiceEngineContract.resolveEngineOrder(
            setOf(EcosystemPackages.MADHU_STT, EcosystemPackages.MADHUMANGAL),
        )
        assertEquals(VoiceEngineContract.DEFAULT_LOOKUP_PRIORITY, canonicalOrder)
        assertTrue(VoiceEngineContract.shouldReconnectOnError(VoiceEngineContract.ERROR_EPIPE))
        assertTrue(VoiceEngineContract.shouldReconnectOnError(VoiceEngineContract.ERROR_DEAD_OBJECT))
        assertFalse(VoiceEngineContract.shouldReconnectOnError(VoiceEngineContract.ERROR_SESSION_PREEMPTED))
    }

    @Test
    fun `ecosystem packages expose canonical reverse dns ids and legacy aliases`() {
        assertEquals("io.github.fossrevive.madhumangal", EcosystemPackages.MADHUMANGAL)
        assertEquals("io.github.fossrevive.madhumangal.beta", EcosystemPackages.MADHUMANGAL_BETA)
        assertEquals("io.github.fossrevive.qr", EcosystemPackages.MADHU_QR)
        assertEquals("io.github.fossrevive.stt", EcosystemPackages.MADHU_STT)
        assertEquals("io.github.fossrevive.assistant", EcosystemPackages.MADHU_ASSISTANT)
        assertEquals("io.github.fossrevive.dbviewer", EcosystemPackages.MADHU_DB_VIEWER)
        assertEquals("io.github.fossrevive.toggles", EcosystemPackages.MADHU_TOGGLES)

        assertEquals(
            EcosystemPackages.MADHUMANGAL,
            EcosystemPackages.canonicalize(EcosystemPackages.LEGACY_MADHUMANGAL),
        )
        assertEquals(
            EcosystemPackages.MADHU_STT,
            EcosystemPackages.canonicalize(EcosystemPackages.LEGACY_MADHU_STT),
        )
        assertEquals(7, EcosystemPackages.ALL_CANONICAL.size)
    }

    @Test
    fun `caller auth verifies sha256 allowlist without signature lock-in`() {
        assertFalse(CallerAuthSpec.REQUIRES_SIGNATURE_PROTECTION_LEVEL)
        assertFalse(CallerAuthSpec.TRUST_BARE_INTENT_CALLER_EXTRAS)

        val digest = "ab:cd:ef:01:23:45:67:89:ab:cd:ef:01:23:45:67:89:ab:cd:ef:01:23:45:67:89:ab:cd:ef:01:23:45:67:89"
        val res = CallerAuthSpec.verifyCallerCertificates(
            candidatePackages = listOf("com.partner.app"),
            certDigestsByPackage = mapOf("com.partner.app" to setOf(digest)),
            allowlist = mapOf("com.partner.app" to setOf(CallerAuthSpec.normalizeSha256(digest))),
        )
        assertTrue(res.authorized)
        assertEquals("com.partner.app", res.packageName)
    }

    @Test
    fun `db inspector redacts tink and vault columns`() {
        assertTrue(DbInspectorContract.DEV_FLAVOR_ONLY)
        assertTrue(DbInspectorContract.READ_ONLY)
        val redacted = DbInspectorContract.redactRow(
            mapOf(
                "id" to 1,
                "tink_keyset_json" to "{\"secret\":1}",
                "vault_master_key" to "abc",
                "title" to "Notes",
            ),
        )
        assertEquals(1, redacted["id"])
        assertEquals(DbInspectorContract.REDACTED_VALUE, redacted["tink_keyset_json"])
        assertEquals(DbInspectorContract.REDACTED_VALUE, redacted["vault_master_key"])
        assertEquals("Notes", redacted["title"])
    }

    @Test
    fun `plugin metadata parses valid descriptor and rejects unknown version`() {
        val valid = PluginMetadataContract.parseAndValidate(
            packageName = "com.example.plugin",
            componentName = "com.example.plugin.QrToolActivity",
            metaData = mapOf(
                PluginMetadataContract.META_CONTRACT_VERSION to 1,
                PluginMetadataContract.META_CAPABILITY to "screen_tool",
                PluginMetadataContract.META_DISPLAY_NAME to "Example QR",
                PluginMetadataContract.META_ENTRYPOINT_ACTION to "com.example.action.QR",
            ),
        )
        assertNotNull(valid)
        assertEquals(PluginMetadataContract.PluginCapability.SCREEN_TOOL, valid.capability)

        val invalid = PluginMetadataContract.parseAndValidate(
            packageName = "com.example.plugin",
            componentName = "com.example.plugin.QrToolActivity",
            metaData = mapOf(
                PluginMetadataContract.META_CONTRACT_VERSION to 99,
                PluginMetadataContract.META_CAPABILITY to "screen_tool",
                PluginMetadataContract.META_DISPLAY_NAME to "Example QR",
                PluginMetadataContract.META_ENTRYPOINT_ACTION to "com.example.action.QR",
            ),
        )
        assertNull(invalid)
    }
}
