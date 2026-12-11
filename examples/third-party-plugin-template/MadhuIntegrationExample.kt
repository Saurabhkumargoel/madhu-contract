/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package com.example.madhuplugin

import dev.madhu.contract.CallerAuthSpec
import dev.madhu.contract.ScreenQrContract

/**
 * Pure-Kotlin integration sample demonstrating how a 3rd-party plugin builds
 * a zero-permission Madhu QR scan request and parses the returned results.
 */
object MadhuIntegrationExample {
    fun createScreenScanRequest(): ScreenQrContract.QrIntentSpec =
        ScreenQrContract.buildScanScreenQrSpec(hints = mapOf("source" to "example-plugin"))

    fun createPngPipeShareRequest(packageName: String, frameId: String): ScreenQrContract.QrIntentSpec {
        val pipeUri = ScreenQrContract.buildPipeUri(callerPackage = packageName, frameToken = frameId)
        return ScreenQrContract.buildSendImageSpec(contentUri = pipeUri)
    }

    fun handleScanResponse(extras: Map<String, Any?>): List<ScreenQrContract.QrResult> =
        ScreenQrContract.parseResults(extras)

    fun isTrustedMadhuHost(
        callingPackages: List<String>,
        certDigestsByPkg: Map<String, Set<String>>,
        allowlist: Map<String, Set<String>>,
    ): Boolean =
        CallerAuthSpec.verifyCallerCertificates(
            candidatePackages = callingPackages,
            certDigestsByPackage = certDigestsByPkg,
            allowlist = allowlist,
        ).authorized
}
