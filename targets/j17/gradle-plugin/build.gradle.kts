plugins {
    kotlin("jvm")
    `java-gradle-plugin`
    id("kobol.compact.target")
}

gradlePlugin {
    plugins {
        create("kobol17") {
            id = "org.kobol-lang17"
            implementationClass = "org.kobol_lang.compact.gradle.KobolPlugin"
            displayName = "Kobol 17 Gradle Plugin"
            description = "Compiles Kobol (.kbl) sources to Java 17-compatible JVM bytecode."
            tags = listOf("kobol", "cobol", "jvm", "compiler", "language", "java17")
        }
    }
}

dependencies {
    implementation(project(":targets:j17:compiler-17"))

    testImplementation(gradleTestKit())
    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.jar {
    archiveFileName.set("kobol-gradle-plugin-17.jar")
}

tasks.test {
    useJUnitPlatform()
}
