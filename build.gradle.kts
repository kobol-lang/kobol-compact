import java.io.File
import java.util.zip.ZipFile
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.plugins.signing.SigningExtension

plugins {
    kotlin("jvm") version "2.4.21" apply false
    id("com.gradleup.nmcp") version "1.6.2" apply false
    id("com.gradleup.nmcp.aggregation") version "1.6.2"
}

allprojects {
    group = "org.kobol-lang.compact"
    version = property("kobolVersion") as String

    repositories {
        mavenCentral()
    }
}

val targetProjects = subprojects.filter {
    it.path.startsWith(":targets:j8:") || it.path.startsWith(":targets:j17:")
}
val centralProjects = targetProjects.filter {
    !it.name.startsWith("gradle-plugin-")
}

configure(targetProjects) {
    if (this in centralProjects) apply(plugin = "com.gradleup.nmcp")
    apply(plugin = "maven-publish")
    apply(plugin = "signing")

    val target = if (path.startsWith(":targets:j8:")) "8" else "17"
    val artifactPrefix = when (name.removeSuffix("-$target")) {
        "runtime" -> "runtime"
        "stdlib" -> "stdlib"
        "compiler" -> "compiler"
        "facade" -> "kobolc"
        "gradle-plugin" -> "kobol-gradle-plugin"
        else -> error("Unknown Compact target module: $path")
    }

    plugins.withId("java") {
        extensions.configure<JavaPluginExtension> {
            withSourcesJar()
            withJavadocJar()
        }

        extensions.configure<PublishingExtension> {
            publications.withType<MavenPublication>().configureEach {
                if (name == "pluginMaven") {
                    artifactId = "$artifactPrefix-$target"
                }
                pom {
                    name.set("${project.group}:$artifactPrefix-$target")
                    description.set("Kobol Compact $target ${project.name} module.")
                    url.set("https://kobol-lang.org/")
                    licenses {
                        license {
                            name.set("Eclipse Public License - v 2.0")
                            url.set("https://www.eclipse.org/legal/epl-2.0/")
                        }
                    }

                    developers {
                        developer {
                            id.set("mrtinkz")
                            name.set("Kobol Lang")
                            url.set("https://github.com/mrtinkz")
                        }
                    }
                    scm {
                        url.set("https://github.com/kobol-lang/kobol-compact")
                        connection.set("scm:git:git://github.com/kobol-lang/kobol-compact.git")
                        developerConnection.set(
                            "scm:git:ssh://git@github.com/kobol-lang/kobol-compact.git",
                        )
                    }
                }
            }
            publications {
                if (findByName("mavenJava") == null &&
                    name != "gradle-plugin-$target"
                ) {
                    create<MavenPublication>("mavenJava") {
                        from(components["java"])
                        artifactId = "$artifactPrefix-$target"
                    }
                }
            }
        }

        val signingKey = providers.gradleProperty("signingInMemoryKey").orNull
        val signingPassword = providers.gradleProperty("signingInMemoryKeyPassword").orNull
        if (!signingKey.isNullOrBlank()) {
            extensions.configure<SigningExtension> {
                useInMemoryPgpKeys(
                    providers.gradleProperty("signingInMemoryKeyId").orNull,
                    signingKey,
                    signingPassword,
                )
                sign(extensions.getByType<PublishingExtension>().publications)
            }
        }
    }
}

nmcpAggregation {
    centralPortal {
        username = System.getenv("MAVEN_CENTRAL_USERNAME").orEmpty()
        password = System.getenv("MAVEN_CENTRAL_PASSWORD").orEmpty()
        publicationName = "kobol-compact"
    }
}

dependencies {
    centralProjects.forEach { module ->
        add("nmcpAggregation", project(module.path))
    }
}

fun jarPath(target: String, module: String, name: String): File =
    rootProject.file("targets/j$target/$module/build/libs/$name")

fun targetJarNames(target: String): List<Pair<String, String>> = listOf(
    "runtime" to "kobol-runtime-$target.jar",
    "stdlib" to "kobol-stdlib-$target.jar",
    "compiler" to "kobol-compiler-$target.jar",
    "facade" to "kobolc-$target.jar",
    "gradle-plugin" to "kobol-gradle-plugin-$target.jar",
)

fun classMajor(bytes: ByteArray): Int {
    require(bytes.size >= 8) { "Truncated class file" }
    require(
        bytes[0] == 0xCA.toByte() &&
            bytes[1] == 0xFE.toByte() &&
            bytes[2] == 0xBA.toByte() &&
            bytes[3] == 0xBE.toByte(),
    ) { "Not a class file" }
    return ((bytes[6].toInt() and 0xFF) shl 8) or (bytes[7].toInt() and 0xFF)
}

fun verifyJar(jar: File, target: String, expectedMajor: Int) {
    require(jar.exists()) { "Missing jar: ${jar.path}" }
    var ownClasses = 0
    ZipFile(jar).use { zip ->
        val classes = zip.entries().toList().filter { !it.isDirectory && it.name.endsWith(".class") }
        require(classes.isNotEmpty()) { "No classes in ${jar.path}" }
        classes.forEach { entry ->
            require(entry.name != "module-info.class") { "module-info.class leaked into ${jar.path}" }
            val major = zip.getInputStream(entry).use { it.readBytes() }.let(::classMajor)
            require(major <= expectedMajor) {
                "${jar.name}!${entry.name} has major $major; target $target allows $expectedMajor"
            }
            if (entry.name.startsWith("org/kobol_lang/compact/")) {
                require(major == expectedMajor) {
                    "${jar.name}!${entry.name} has major $major; expected $expectedMajor"
                }
                ownClasses++
            }
        }
    }
    require(ownClasses > 0) { "No org/kobol_lang/compact classes in ${jar.path}" }
}

val jarTasks = listOf("8", "17").flatMap { target ->
    targetJarNames(target).map { (module, _) -> ":targets:j$target:$module-$target:jar" }
}

tasks.register("verifyBytecode") {
    group = "verification"
    description = "Checks every shipped jar against the j8/j17 classfile major gates."
    dependsOn(jarTasks)
    doLast {
        mapOf("8" to 52, "17" to 61).forEach { (target, major) ->
            targetJarNames(target).forEach { (module, name) ->
                verifyJar(jarPath(target, module, name), target, major)
            }
        }
        println("Bytecode gates passed: j8=52, j17=61")
    }
}

fun registerReleaseZip(target: String) = tasks.register<Zip>("release$target") {
    group = "distribution"
    description = "Assembles the kobol-$target release archive."
    dependsOn(targetJarNames(target).map { (module, _) -> ":targets:j$target:$module-$target:jar" })
    archiveFileName.set("kobol-$target-${project.version}.zip")
    destinationDirectory.set(rootProject.layout.buildDirectory.dir("distributions"))

    from(rootProject.file("README.md"))
    from(rootProject.file("LICENSE"))
    from(rootProject.file("LICENSE-EPL-2.0.txt"))
    from(rootProject.file("NOTICE"))
    from(rootProject.file("docs")) { into("docs") }
    targetJarNames(target).forEach { (module, name) ->
        from(jarPath(target, module, name)) { into("lib") }
    }
}

val release8 = registerReleaseZip("8")
val release17 = registerReleaseZip("17")

tasks.register("releaseArchives") {
    group = "distribution"
    description = "Assembles both kobol-8 and kobol-17 release archives."
    dependsOn("verifyBytecode", release8, release17)
}
