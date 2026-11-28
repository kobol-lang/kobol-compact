plugins {
    kotlin("jvm")
    id("kobol.compact.target")
}

dependencies {
    implementation(libs.slf4j.api)
    runtimeOnly(libs.slf4j.simple)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.jar {
    archiveFileName.set("kobol-runtime-17.jar")
}

tasks.test {
    useJUnitPlatform()
}
