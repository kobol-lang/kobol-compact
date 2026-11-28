pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

rootProject.name = "kobol-compact"

includeBuild("build-logic")

include(
    ":targets:j8:runtime",
    ":targets:j8:stdlib",
    ":targets:j8:compiler",
    ":targets:j8:facade",
    ":targets:j8:gradle-plugin",
    ":targets:j17:runtime",
    ":targets:j17:stdlib",
    ":targets:j17:compiler",
    ":targets:j17:facade",
    ":targets:j17:gradle-plugin",
)
