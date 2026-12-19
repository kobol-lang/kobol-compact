plugins {
    kotlin("jvm")
    id("kobol.compact.target")
}

dependencies {
    implementation(project(":targets:j8:runtime-8"))
    implementation(libs.javalin8)
    implementation(libs.okhttp)

    compileOnly(libs.mongodb)
    testImplementation(libs.mongodb)

    compileOnly(libs.jedis)
    testImplementation(libs.jedis)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testRuntimeOnly(libs.h28)
}

tasks.jar {
    archiveFileName.set("kobol-stdlib-8.jar")
}

tasks.test {
    useJUnitPlatform()
}
