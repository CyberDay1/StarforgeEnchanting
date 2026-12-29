plugins {
    java
    id("net.neoforged.moddev")
}

val modId = property("mod_id") as String
val modVersion = property("mod_version") as String
val mcVersion = property("mc_version") as String
val javaVersion = (property("java_version") as String).toInt()

val expandProps = mapOf(
    "mod_id" to modId,
    "mod_version" to modVersion,
    "mod_name" to property("mod_name"),
    "mod_author" to property("mod_author"),
    "license" to property("license"),
    "mod_description" to property("mod_description"),
    "loader_version_range" to property("loader_version_range"),
    "neo_version_range" to property("neo_version_range"),
    "mc_version_range" to property("mc_version_range"),
)

group = property("group") as String
version = "$modVersion+$mcVersion"
base.archivesName.set("$modId-neoforge")

java.toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))

// These APIs are used only when their mods are installed. Never bundle them in a release.
repositories {
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
}

val claimsVersion = property("opac_version") as String
val apothicVersion = findProperty("apothic_enchanting_version") as String?
dependencies {
    compileOnly("maven.modrinth:open-parties-and-claims:neoforge-$mcVersion-$claimsVersion") { isTransitive = false }
    if (apothicVersion != null) {
        compileOnly("maven.modrinth:apothic-enchanting:$mcVersion-$apothicVersion") { isTransitive = false }
    }
}

// Only include the optional plugin on Minecraft versions with a matching KubeJS API.
val kubejsVersion = findProperty("kubejs_version") as String?
if (kubejsVersion != null) {
    repositories {
        exclusiveContent {
            forRepository { maven("https://maven.latvian.dev/releases") }
            filter { includeGroup("dev.latvian.mods") }
        }
    }
    dependencies {
        compileOnly("dev.latvian.mods:kubejs-neoforge:$kubejsVersion") { isTransitive = false }
        compileOnly("dev.latvian.mods:rhino:2101.2.8-build.91") { isTransitive = false }
    }
} else {
    sourceSets.main {
        java.exclude("**/compat/kubejs/**")
        resources.exclude("kubejs.plugins.txt")
    }
}

// GameTests became registry-driven at 1.21.5.
val gameTestEra = if (stonecutter.eval(mcVersion, ">=1.21.5")) "registry" else "legacy"

// Data formats: recipe ingredients changed at 1.21.2, loot tables and recipe advancements at 26.3.
val recipeEra = if (stonecutter.eval(mcVersion, ">=1.21.2")) "1.21.2" else "1.21.1"
val lootEra = if (stonecutter.eval(mcVersion, ">=26.3")) "26.3" else "1.21.1"
sourceSets.main { resources.srcDirs(rootProject.file("src/data/recipe/$recipeEra"), rootProject.file("src/data/loot/$lootEra")) }

// Dev-only test mod (starforge_enchanting_test): GameTests + test datapack. Not in the release jar.
val gametest: SourceSet = sourceSets.create("gametest") {
    java.exclude(if (gameTestEra == "registry") "**/legacy/**" else "**/registry/**")
    if (mcVersion == "26.1.2" && providers.environmentVariable("STARFORGE_TESTS").orNull == "apothic_levels") {
        resources.srcDir(rootProject.file("src/gametest/fixtures/apothic/26.1.2"))
    }
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

neoForge {
    version = property("neo_version") as String
    runs {
        register("server") {
            server()
            gameDirectory = file("run-server")
            programArgument("--nogui")
        }
        register("gameTestServer") {
            type = "gameTestServer"
            gameDirectory = file("run-gametest")
            sourceSet = gametest
            systemProperty("neoforge.enabledGameTestNamespaces", "starforge_enchanting_test")
        }
    }
    mods {
        register(modId) { sourceSet(sourceSets.main.get()) }
        register("starforge_enchanting_test") { sourceSet(gametest) }
    }
}

neoForge.addModdingDependenciesTo(gametest)
configurations[gametest.compileOnlyConfigurationName].extendsFrom(configurations.compileOnly.get())

tasks.named("createMinecraftArtifacts") { dependsOn("stonecutterGenerate") }

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
}

tasks.withType<ProcessResources>().configureEach {
    inputs.properties(expandProps)
    filesMatching("META-INF/neoforge.mods.toml") { expand(expandProps) }
}

tasks.named<Jar>("jar") { from(rootProject.file("LICENSE")) }
