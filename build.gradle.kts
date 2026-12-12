/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

import java.util.Properties

plugins {
    kotlin("jvm") version "2.2.10" apply false
}

val versionProps = Properties().apply {
    file("version.properties").inputStream().use { load(it) }
}

val contractVersion = buildString {
    append(versionProps.getProperty("MAJOR"))
    append(".")
    append(versionProps.getProperty("MINOR"))
    append(".")
    append(versionProps.getProperty("PATCH"))
    val stage = versionProps.getProperty("STAGE")
    val devBuild = versionProps.getProperty("DEV_BUILD")
    if (!stage.isNullOrBlank()) {
        append("-").append(stage)
        if (!devBuild.isNullOrBlank()) {
            append(".").append(devBuild)
        }
    }
}

allprojects {
    group = "dev.madhu.contract"
    version = contractVersion
}
