/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract

/**
 * Dev-flavor-only read-only ContentProvider contract for inspecting database
 * tables, Room schema metadata, and embedding statistics.
 *
 * Enforces mandatory redaction of Tink/Vault and secret-bearing columns.
 */
object DbInspectorContract {
    const val CONTRACT_VERSION = 1

    /** Inspector provider MUST only be registered in dev/debug build flavors. */
    const val DEV_FLAVOR_ONLY = true

    /** Inspector provider is strictly read-only (insert/update/delete unsupported). */
    const val READ_ONLY = true

    const val AUTHORITY_SUFFIX = ".madhu.db.inspector"

    const val PATH_TABLES = "tables"
    const val PATH_ROOM_SCHEMA = "room_schema"
    const val PATH_EMBEDDING_STATS = "embedding_stats"

    const val REDACTED_VALUE = "[REDACTED_SECRET]"

    /** Substrings identifying Tink, Vault, or credential columns that MUST be redacted. */
    val SECRET_COLUMN_PATTERNS: Set<String> = setOf(
        "tink",
        "keyset",
        "vault",
        "secret",
        "cipher",
        "master_key",
        "private_key",
        "token",
        "password",
        "salt",
        "hmac",
    )

    fun buildAuthority(applicationId: String): String {
        require(applicationId.isNotBlank()) { "applicationId must not be blank" }
        return "$applicationId$AUTHORITY_SUFFIX"
    }

    fun buildUri(applicationId: String, path: String): String {
        require(path in setOf(PATH_TABLES, PATH_ROOM_SCHEMA, PATH_EMBEDDING_STATS)) {
            "Unsupported DbInspector path: $path"
        }
        return "content://${buildAuthority(applicationId)}/$path"
    }

    /** Returns true if [columnName] matches any mandatory Tink/Vault secret pattern. */
    fun isSecretColumn(columnName: String): Boolean {
        val lower = columnName.lowercase()
        return SECRET_COLUMN_PATTERNS.any { pattern -> lower.contains(pattern) }
    }

    /** Redacts all secret-bearing column values in a row map before IPC return. */
    fun redactRow(row: Map<String, Any?>): Map<String, Any?> =
        row.mapValues { (column, value) ->
            if (isSecretColumn(column) && value != null) REDACTED_VALUE else value
        }
}
