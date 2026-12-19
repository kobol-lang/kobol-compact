plugins {
    id("org.jetbrains.kotlin.jvm")
}

val targetId = if (project.path.startsWith(":targets:j8")) "8" else "17"
val jvmNumber = if (targetId == "8") 8 else 17
val javalinVersion = if (targetId == "8") "4.6.8" else "7.3.0"
val lsp4jVersion = if (targetId == "8") "0.20.1" else "1.0.0"
val h2Version = if (targetId == "8") "1.4.200" else "2.5.252"
val defaultHttpTransport = if (targetId == "8") "jdk" else "java11"
val patchMarker = if (targetId == "8") "PATCH" else "none"

group = "org.kobol-lang.compact"
version = rootProject.property("kobolVersion") as String

kotlin {
    jvmToolchain(jvmNumber)
}

val commonRoot = rootProject.layout.projectDirectory.dir("common")
val moduleName = project.name.removeSuffix("-$targetId")

fun addCommonSource(sourceSetName: String) {
    val dir = commonRoot.dir(moduleName).dir("src/$sourceSetName/kotlin")
    if (dir.asFile.exists()) {
        kotlin.sourceSets.named(sourceSetName) { kotlin.srcDir(dir) }
    }
}

if (moduleName != "facade") {
    addCommonSource("main")
    addCommonSource("test")
}

val generatedBuildInfo = layout.buildDirectory.dir("generated/buildinfo/kotlin")
val generateBuildInfo by tasks.registering {
    inputs.property("targetId", targetId)
    inputs.property("version", project.version.toString())
    outputs.dir(generatedBuildInfo)
    doLast {
        val file = generatedBuildInfo.get().file("org/kobol_lang/compact/BuildInfo.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package org.kobol_lang.compact

            /**
             * Target identity and feature profile.
             * Generated per distribution; common sources read this, never a sibling repo.
             */
            object BuildInfo {
                const val TARGET_ID = "$targetId"
                const val VERSION = "${project.version}"
                const val CLI = "kobol-$targetId"
                const val COMPILER = "kobolc-$targetId"
                const val COMPILER_JAR = "kobolc-$targetId.jar"
                const val GROUP = "org.kobol-lang.compact"
                const val RUNTIME_ARTIFACT = "runtime-$targetId"
                const val STDLIB_ARTIFACT = "stdlib-$targetId"
                const val RUNTIME_JAR = "kobol-runtime-$targetId.jar"
                const val STDLIB_JAR = "kobol-stdlib-$targetId.jar"
                const val HOME_ENV = "KOBOL_${targetId}_HOME"
                const val JVM_VERSION: Int = ${if (targetId == "8") 52 else 61}
                const val JAVALIN = "$javalinVersion"
                const val MONGODB = "5.15.0"
                const val JEDIS = "8.1.0"
                const val SLF4J = "2.0.20"
                const val DEFAULT_HTTP_TRANSPORT = "$defaultHttpTransport"
                const val HTTP_PATCH_MARKER = "$patchMarker"
            }
            """.trimIndent() + "\n",
        )
    }
}

kotlin.sourceSets.named("main") { kotlin.srcDir(generatedBuildInfo) }
tasks.named("compileKotlin") { dependsOn(generateBuildInfo) }
tasks.matching { it.name.endsWith("SourcesJar", ignoreCase = true) }.configureEach {
    dependsOn(generateBuildInfo)
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    maxParallelForks = 1
}
