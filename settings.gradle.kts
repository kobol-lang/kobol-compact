pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "kobol-compact"

includeBuild("build-logic")

val compactProjects = listOf(
    ":targets:j8:runtime-8",
    ":targets:j8:stdlib-8",
    ":targets:j8:compiler-8",
    ":targets:j8:facade-8",
    ":targets:j8:gradle-plugin-8",
    ":targets:j17:runtime-17",
    ":targets:j17:stdlib-17",
    ":targets:j17:compiler-17",
    ":targets:j17:facade-17",
    ":targets:j17:gradle-plugin-17",
)
include(*compactProjects.toTypedArray())

compactProjects.forEach { path ->
    val sourceName = path.substringAfterLast(':').removeSuffix("-8").removeSuffix("-17")
    project(path).projectDir = file("targets/${path.split(':')[2]}/$sourceName")
}
