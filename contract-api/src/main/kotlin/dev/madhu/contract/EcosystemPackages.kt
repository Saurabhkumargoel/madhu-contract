/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract

/**
 * Canonical reverse-DNS Android `applicationId` constants for the Madhu
 * ecosystem (`io.github.fossrevive.*`), plus `LEGACY_*` fallback aliases
 * (`com.madhumangal.*`) for transition-period IPC and plugin discovery.
 */
object EcosystemPackages {
    const val CANONICAL_NAMESPACE = "io.github.fossrevive"
    const val LEGACY_NAMESPACE = "com.madhumangal"

    // Canonical reverse-DNS applicationIds
    const val MADHUMANGAL = "io.github.fossrevive.madhumangal"
    const val MADHUMANGAL_BETA = "io.github.fossrevive.madhumangal.beta"
    const val MADHU_QR = "io.github.fossrevive.qr"
    const val MADHU_STT = "io.github.fossrevive.stt"
    const val MADHU_ASSISTANT = "io.github.fossrevive.assistant"
    const val MADHU_DB_VIEWER = "io.github.fossrevive.dbviewer"
    const val MADHU_TOGGLES = "io.github.fossrevive.toggles"

    // Legacy com.madhumangal.* fallback aliases for transition discovery
    const val LEGACY_MADHUMANGAL = "com.madhumangal"
    const val LEGACY_MADHUMANGAL_BETA = "com.madhumangal.beta"
    const val LEGACY_MADHU_QR = "com.madhumangal.qr"
    const val LEGACY_MADHU_STT = "com.madhumangal.stt"
    const val LEGACY_MADHU_ASSISTANT = "com.madhumangal.assistant"
    const val LEGACY_MADHU_DB_VIEWER = "com.madhumangal.dbviewer"
    const val LEGACY_MADHU_TOGGLES = "com.madhumangal.toggles"

    /** Ordered candidate lists (canonical first, legacy fallback second). */
    val MADHUMANGAL_CANDIDATES: List<String> = listOf(
        MADHUMANGAL,
        MADHUMANGAL_BETA,
        LEGACY_MADHUMANGAL,
        LEGACY_MADHUMANGAL_BETA,
    )
    val QR_CANDIDATES: List<String> = listOf(MADHU_QR, LEGACY_MADHU_QR)
    val STT_CANDIDATES: List<String> = listOf(MADHU_STT, LEGACY_MADHU_STT)
    val ASSISTANT_CANDIDATES: List<String> = listOf(MADHU_ASSISTANT, LEGACY_MADHU_ASSISTANT)
    val DB_VIEWER_CANDIDATES: List<String> = listOf(MADHU_DB_VIEWER, LEGACY_MADHU_DB_VIEWER)
    val TOGGLES_CANDIDATES: List<String> = listOf(MADHU_TOGGLES, LEGACY_MADHU_TOGGLES)

    /** Maps each legacy applicationId to its canonical `io.github.fossrevive.*` replacement. */
    val LEGACY_TO_CANONICAL: Map<String, String> = mapOf(
        LEGACY_MADHUMANGAL to MADHUMANGAL,
        LEGACY_MADHUMANGAL_BETA to MADHUMANGAL_BETA,
        LEGACY_MADHU_QR to MADHU_QR,
        LEGACY_MADHU_STT to MADHU_STT,
        LEGACY_MADHU_ASSISTANT to MADHU_ASSISTANT,
        LEGACY_MADHU_DB_VIEWER to MADHU_DB_VIEWER,
        LEGACY_MADHU_TOGGLES to MADHU_TOGGLES,
    )

    val ALL_CANONICAL: Set<String> = setOf(
        MADHUMANGAL,
        MADHUMANGAL_BETA,
        MADHU_QR,
        MADHU_STT,
        MADHU_ASSISTANT,
        MADHU_DB_VIEWER,
        MADHU_TOGGLES,
    )

    /** Returns the canonical applicationId for [packageName] if it is a known legacy alias, else [packageName]. */
    fun canonicalize(packageName: String): String = LEGACY_TO_CANONICAL[packageName] ?: packageName
}
