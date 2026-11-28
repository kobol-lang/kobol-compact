import java.io.File
import java.util.zip.ZipFile

plugins {
    kotlin("jvm") version "2.4.21" apply false
}

allprojects {
    group = "dev.kobol.compact"
    version = property("kobolVersion") as String

    repositories {
        mavenCentral()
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
            if (entry.name.startsWith("dev/kobol/compact/")) {
                require(major == expectedMajor) {
                    "${jar.name}!${entry.name} has major $major; expected $expectedMajor"
                }
                ownClasses++
            }
        }
    }
    require(ownClasses > 0) { "No dev/kobol/compact classes in ${jar.path}" }
}

val jarTasks = listOf("8", "17").flatMap { target ->
    targetJarNames(target).map { (module, _) -> ":targets:j$target:$module:jar" }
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
    dependsOn(targetJarNames(target).map { (module, _) -> ":targets:j$target:$module:jar" })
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
