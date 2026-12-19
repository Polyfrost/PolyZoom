import net.ltgt.gradle.errorprone.errorprone

plugins {
    id("net.fabricmc.fabric-loom-remap") version("1.19.+")
    id("ploceus") version("1.19.+")
    id("net.ltgt.errorprone") version("5.1.1")
    id("me.modmuss50.mod-publish-plugin") version("2.2.1")
}

group = "org.polyfrost"
version = "mod_version"()

ploceus {
    setIntermediaryGeneration(2)
}

java.toolchain {
    languageVersion = JavaLanguageVersion.of(25)
}

configurations.configureEach {
    exclude(group = "org.lwjgl.lwjgl")
}

repositories {
    mavenLocal()
    maven("https://repo.polyfrost.org/releases")
    maven("https://maven.cloverclient.com/releases")
    google()
}

dependencies {
    minecraft("com.mojang:minecraft:${"minecraft_version"()}")

    mappings(ploceus!!.featherMappings("feather_version"()))

    modImplementation("net.fabricmc:fabric-loader:${"fabric_version"()}")
    ploceus.dependOsl("osl_version"())

    modImplementation("org.polyfrost.oneconfig:${"minecraft_version"()}-ornithe:${"oneconfig_version"()}")

    errorprone("com.google.errorprone:error_prone_core:${"errorprone_version"()}")
}

tasks.withType<JavaCompile>().configureEach {
    options.errorprone {
        disableAllChecks = true
        error("UnnecessarilyFullyQualified")
    }
}

tasks.processResources {
    val v = project.version
    val oc = "oneconfig_version"()
    inputs.property("version", v)
    inputs.property("oneconfigVersion", oc)

    filesMatching("fabric.mod.json") {
        expand("version" to v, "oneconfig_version" to oc)
    }
}

val modrinthToken = listOf("oneconfig.publish.modrinth.token", "publish.modrinth.token", "modrinth.token")
    .firstNotNullOfOrNull { findProperty(it) }?.toString()?.takeIf { it.isNotBlank() }

val currentChangelog = "mod_version"().let { changelogVersion ->
    providers.fileContents(layout.projectDirectory.file("CHANGELOG.md")).asText.map { text ->
        val lines = text.lines()
        val start = lines.indexOfFirst { it.trimEnd() == "## $changelogVersion" }
        if (start < 0) throw GradleException("CHANGELOG.md has no section for $changelogVersion.")
        val end = (start + 1 until lines.size).firstOrNull { lines[it].startsWith("#") } ?: lines.size
        lines.subList(start + 1, end).joinToString("\n").trim()
            .ifEmpty { throw GradleException("CHANGELOG.md section for $changelogVersion is empty.") }
    }
}

publishMods {
    file = tasks.remapJar.flatMap { it.archiveFile }
    displayName = project.version.toString()
    version = project.version.toString()
    changelog = currentChangelog
    type = STABLE
    modLoaders.add("ornithe")
    dryRun = modrinthToken == null

    modrinth {
        projectId = "KRkUREPv"
        accessToken = modrinthToken.orEmpty()
        minecraftVersions.add("minecraft_version"())
        requires("oneconfig")
    }
}

operator fun String.invoke() = rootProject.providers.gradleProperty(this).orNull
    ?: error("Property $this not found")