plugins {
    kotlin("jvm")
    id("kobol.compact.target")
}

dependencies {
    implementation(project(":targets:j8:runtime-8"))
    implementation(project(":targets:j8:stdlib-8"))

    implementation(libs.asm.core)
    implementation(libs.asm.util)
    implementation(libs.kotlin.metadata)
    implementation(libs.lsp4j8)
    implementation(libs.slf4j.api)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.jar {
    archiveFileName.set("kobol-compiler-8.jar")
}

tasks.test {
    useJUnitPlatform()
}
