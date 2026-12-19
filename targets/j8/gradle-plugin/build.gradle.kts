plugins {
    kotlin("jvm")
    `java-gradle-plugin`
    id("kobol.compact.target")
}

gradlePlugin {
    plugins {
        create("kobol8") {
            id = "org.kobol-lang8"
            implementationClass = "org.kobol_lang.compact.gradle.KobolPlugin"
            displayName = "Kobol 8 Gradle Plugin"
            description = "Compiles Kobol (.kbl) sources to Java 8-compatible JVM bytecode."
            tags = listOf("kobol", "cobol", "jvm", "compiler", "language", "java8")
        }
    }
}

dependencies {
    implementation(project(":targets:j8:compiler-8"))

    testImplementation(gradleTestKit())
    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.jar {
    archiveFileName.set("kobol-gradle-plugin-8.jar")
}

tasks.test {
    useJUnitPlatform()
}
