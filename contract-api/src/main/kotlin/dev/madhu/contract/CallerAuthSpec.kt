/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract

/**
 * Caller authentication contract for [IAgentDispatch] and bound IPC services.
 *
 * Services MUST authenticate callers using:
 * `Binder.getCallingUid()` -> `PackageManager.getPackagesForUid()` ->
 * `GET_SIGNING_CERTIFICATES` SHA-256 allowlist verification.
 *
 * Explicitly forbids `protectionLevel="signature"` lock-in and spoofable
 * bare-Intent caller extras.
 */
object CallerAuthSpec {
    const val CONTRACT_VERSION = 1

    /** Services must allow third-party signed callers via SHA-256 allowlist. */
    const val REQUIRES_SIGNATURE_PROTECTION_LEVEL = false

    /** Bare Intent extras (e.g., caller_pkg) are spoofable and MUST NOT be trusted. */
    const val TRUST_BARE_INTENT_CALLER_EXTRAS = false

    const val DIGEST_ALGORITHM = "SHA-256"

    data class TrustedCallerEntry(
        val packageName: String,
        val sha256CertFingerprints: Set<String>,
    )

    data class CallerVerificationResult(
        val authorized: Boolean,
        val packageName: String? = null,
        val matchedSha256: String? = null,
        val reason: String,
    )

    /** Normalizes a hex SHA-256 fingerprint (strips colons/whitespace, uppercase). */
    fun normalizeSha256(fingerprint: String): String {
        val cleaned = fingerprint.replace(":", "").replace(" ", "").trim().uppercase()
        require(cleaned.length == 64 && cleaned.all { it in '0'..'9' || it in 'A'..'F' }) {
            "Invalid SHA-256 certificate fingerprint: $fingerprint"
        }
        return cleaned
    }

    /**
     * Verifies UID-resolved packages and their GET_SIGNING_CERTIFICATES SHA-256
     * digests against the configured allowlist.
     */
    fun verifyCallerCertificates(
        candidatePackages: List<String>,
        certDigestsByPackage: Map<String, Set<String>>,
        allowlist: Map<String, Set<String>>,
    ): CallerVerificationResult {
        if (candidatePackages.isEmpty()) {
            return CallerVerificationResult(
                authorized = false,
                reason = "No packages resolved for Binder.getCallingUid()",
            )
        }
        for (pkg in candidatePackages) {
            val allowedDigests = allowlist[pkg]?.map(::normalizeSha256)?.toSet() ?: continue
            val actualDigests = certDigestsByPackage[pkg]?.map(::normalizeSha256)?.toSet() ?: emptySet()
            val matched = actualDigests.intersect(allowedDigests).firstOrNull()
            if (matched != null) {
                return CallerVerificationResult(
                    authorized = true,
                    packageName = pkg,
                    matchedSha256 = matched,
                    reason = "Verified via GET_SIGNING_CERTIFICATES SHA-256 allowlist",
                )
            }
        }
        return CallerVerificationResult(
            authorized = false,
            reason = "No package in calling UID matched the SHA-256 certificate allowlist",
        )
    }
}
