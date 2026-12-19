plugins {
    kotlin("jvm")
    id("kobol.compact.target")
}

dependencies {
    implementation(project(":targets:j17:runtime-17"))
    implementation(project(":targets:j17:stdlib-17"))

    implementation(libs.asm.core)
    implementation(libs.asm.util)
    implementation(libs.kotlin.metadata)
    implementation(libs.lsp4j17)
    implementation(libs.slf4j.api)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.jar {
    archiveFileName.set("kobol-compiler-17.jar")
}

tasks.test {
    useJUnitPlatform()
}
