/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract

/**
 * Manifest `<intent-filter>` and `<meta-data>` discovery contract for zero-PR
 * community plugins.
 */
object PluginMetadataContract {
    const val CURRENT_CONTRACT_VERSION = 1

    /** Intent action declared in a plugin's `<intent-filter>` for discovery. */
    const val ACTION_DISCOVER_PLUGIN = "dev.madhu.action.DISCOVER_PLUGIN"

    /** Required `<meta-data>` keys on the exported plugin component. */
    const val META_CONTRACT_VERSION = "dev.madhu.contract.version"
    const val META_CAPABILITY = "dev.madhu.contract.capability"
    const val META_DISPLAY_NAME = "dev.madhu.contract.display_name"
    const val META_ENTRYPOINT_ACTION = "dev.madhu.contract.entrypoint_action"

    enum class PluginCapability(val key: String) {
        SCREEN_TOOL("screen_tool"),
        TEXT_ACTION("text_action"),
        VOICE_ENGINE("voice_engine"),
        DB_INSPECTOR("db_inspector"),
        ;

        companion object {
            fun fromKey(key: String?): PluginCapability? =
                entries.firstOrNull { it.key == key }
        }
    }

    data class PluginDescriptor(
        val packageName: String,
        val componentName: String,
        val contractVersion: Int,
        val capability: PluginCapability,
        val displayName: String,
        val entrypointAction: String,
    )

    /** Validates and parses `<meta-data>` attributes into a [PluginDescriptor]. */
    fun parseAndValidate(
        packageName: String,
        componentName: String,
        metaData: Map<String, Any?>,
    ): PluginDescriptor? {
        val version = (metaData[META_CONTRACT_VERSION] as? Number)?.toInt() ?: return null
        if (version != CURRENT_CONTRACT_VERSION) return null
        val capability = PluginCapability.fromKey(metaData[META_CAPABILITY] as? String) ?: return null
        val displayName = (metaData[META_DISPLAY_NAME] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val entrypoint = (metaData[META_ENTRYPOINT_ACTION] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return PluginDescriptor(
            packageName = packageName,
            componentName = componentName,
            contractVersion = version,
            capability = capability,
            displayName = displayName,
            entrypointAction = entrypoint,
        )
    }
}
