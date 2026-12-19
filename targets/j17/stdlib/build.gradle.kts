plugins {
    kotlin("jvm")
    id("kobol.compact.target")
}

dependencies {
    implementation(project(":targets:j17:runtime-17"))
    implementation(libs.javalin17)
    implementation(libs.okhttp)

    compileOnly(libs.mongodb)
    testImplementation(libs.mongodb)

    compileOnly(libs.jedis)
    testImplementation(libs.jedis)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testRuntimeOnly(libs.h217)
}

kotlin {
    sourceSets.named("main") {
        kotlin.exclude("**/KobolServer.kt")
    }
}

tasks.jar {
    archiveFileName.set("kobol-stdlib-17.jar")
}

tasks.test {
    useJUnitPlatform()
}
