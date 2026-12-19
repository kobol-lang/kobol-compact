plugins {
    kotlin("jvm")
    application
    id("kobol.compact.target")
}

dependencies {
    implementation(project(":targets:j17:compiler-17"))
}

application {
    mainClass.set("org.kobol_lang17.MainKt")
}

tasks.jar {
    archiveFileName.set("kobolc-17.jar")
    manifest {
        attributes["Main-Class"] = "org.kobol_lang17.MainKt"
    }
    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/*.EC")
    exclude("**/module-info.class")
}

val installDir = file("${System.getProperty("user.home")}/.kobol17")

fun appendToShellRc(rcFile: File, marker: String, line: String) {
    val text = if (rcFile.exists()) rcFile.readText() else ""
    if (marker in text) return
    rcFile.appendText("\n# Kobol 17 — added by installLocal\n$line\n")
    println("  → Updated ${rcFile.path}")
}

fun patchUnixPath(binDir: File) {
    val home = System.getProperty("user.home")
    val shell = System.getenv("SHELL") ?: ""
    val binPath = binDir.absolutePath
    val marker = binPath

    when {
        shell.endsWith("fish") -> {
            val rc = File("$home/.config/fish/config.fish")
            rc.parentFile.mkdirs()
            appendToShellRc(rc, marker, "fish_add_path \"$binPath\"")
        }
        shell.endsWith("zsh") -> appendToShellRc(File("$home/.zshrc"), marker, "export PATH=\"\$PATH:$binPath\"")
        else -> {
            val rcName = if (System.getProperty("os.name", "").lowercase().contains("mac")) ".bash_profile" else ".bashrc"
            appendToShellRc(File("$home/$rcName"), marker, "export PATH=\"\$PATH:$binPath\"")
        }
    }
}

fun patchWindowsPath(binDir: File) {
    val literal = binDir.absolutePath.replace("'", "''")
    val ps = listOf(
        "\$bin = '$literal'",
        "\$p = [Environment]::GetEnvironmentVariable('PATH','User'); if (-not \$p) { \$p = '' }",
        "if (\$p.Split(';') -contains \$bin) { Write-Host '  -> Already in User PATH (Windows)' }" +
            " else { [Environment]::SetEnvironmentVariable('PATH', (\$p.TrimEnd(';') + ';' + \$bin).TrimStart(';'), 'User');" +
            " Write-Host '  -> Added to User PATH (Windows)' }",
    ).joinToString("; ")
    val proc = ProcessBuilder("powershell", "-NoProfile", "-Command", ps)
        .redirectErrorStream(true)
        .start()
    print(proc.inputStream.bufferedReader().readText())
    proc.waitFor()
}

tasks.register("installLocal") {
    group = "distribution"
    description = "Installs the kobol-17 CLI into ~/.kobol17/bin and configures PATH"
    dependsOn(tasks.jar)

    doLast {
        val libDir = file("$installDir/lib")
        val binDir = file("$installDir/bin")
        libDir.mkdirs()
        binDir.mkdirs()

        val jar = tasks.jar.get().archiveFile.get().asFile
        val destJar = file("$libDir/kobolc-17.jar")
        jar.copyTo(destJar, overwrite = true)

        val wrapper = file("$binDir/kobol-17")
        wrapper.writeText("#!/bin/sh\nexec java \${JAVA_OPTS} -jar \"$destJar\" \"\$@\"\n")
        wrapper.setExecutable(true)

        file("$binDir/kobol-17.bat").writeText("@echo off\njava %JAVA_OPTS% -jar \"$destJar\" %*\n")

        if (System.getProperty("os.name", "").lowercase().contains("windows")) {
            patchWindowsPath(binDir)
        } else {
            patchUnixPath(binDir)
        }

        println("Installed kobol-17 ${project.version} to $installDir")
    }
}
