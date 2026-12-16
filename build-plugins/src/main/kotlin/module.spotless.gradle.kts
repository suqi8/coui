// Copyright 2025, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0

import com.diffplug.spotless.LineEnding

plugins {
    id("com.diffplug.spotless")
}

val composeKtlintRules = "io.nlopez.compose.rules:ktlint:0.6.3"
val copyrightFile = rootProject.file("spotless/copyright.txt")
val copyrightDelimiter = "^(?![ \\t]*(?:\\/\\/|\\/\\*)).*[\\w].*$"

// Local runs check only the files changed since the merge base with the branch's upstream (Spotless
// ratchet), which skips most of the tree. CI, a branch without an upstream and -Pspotless.full
// check every file; -Pspotless.ratchetFrom=<ref> compares against another ref. Resolved once, in
// the root project, and shared with every module.
val ratchetFromKey = "coui.spotless.ratchetFrom"
val spotlessRatchetFrom: String = with(rootProject.extra) {
    if (!has(ratchetFromKey)) set(ratchetFromKey, resolveRatchetFrom())
    get(ratchetFromKey) as String
}

fun resolveRatchetFrom(): String {
    val providers = rootProject.providers
    if (providers.gradleProperty("spotless.full").isPresent || providers.environmentVariable("CI").isPresent) return ""
    providers.gradleProperty("spotless.ratchetFrom").orNull?.let { return it }
    return providers.exec {
        commandLine("git", "rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{upstream}")
        workingDir = rootProject.rootDir
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim()
}

spotless {
    lineEndings = LineEnding.PLATFORM_NATIVE
    if (spotlessRatchetFrom.isNotEmpty()) ratchetFrom(spotlessRatchetFrom)

    // Each target is one file tree that carries its own excludes. Spotless turns a separate
    // targetExclude pattern into a second tree rooted at the project directory, and a pattern
    // starting with ** cannot be pruned: Gradle then walked every build output (in the root project,
    // the whole repository with docs/node_modules) on each run, which took minutes on Windows.
    kotlin {
        target(
            fileTree("src") {
                include("**/*.kt")
                exclude(
                    "**/icon/**/*.kt",
                    "**/navigation3/ListUtils.kt",
                    "**/navigation3/scene/*.kt",
                    "**/navigation3/ui/*.kt",
                )
            },
        )
        ktlint()
            .customRuleSets(listOf(composeKtlintRules))
            .editorConfigOverride(
                mapOf(
                    "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
                    "ktlint_compose_modifier-missing-check" to "disabled",
                    "ktlint_compose_compositionlocal-allowlist" to "disabled",
                    "ktlint_compose_mutable-state-param-check" to "disabled",
                    "ktlint_compose_parameter-naming" to "disabled",
                    "ktlint_compose_modifier-naming" to "disabled",
                ),
            )
        // Ratcheting would otherwise rewrite the year of every header it touches; existing years stay.
        licenseHeaderFile(copyrightFile, copyrightDelimiter).updateYearWithLatest(false)
    }

    kotlinGradle {
        target(fileTree(projectDir) { include("*.kts") })
        ktlint()
        // Ratcheting would otherwise rewrite the year of every header it touches; existing years stay.
        licenseHeaderFile(copyrightFile, copyrightDelimiter).updateYearWithLatest(false)
    }
}
