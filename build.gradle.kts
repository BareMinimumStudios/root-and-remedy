import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.buildtools.api.ExperimentalBuildToolsApi
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    kotlin("jvm") version libs.versions.kotlin
    alias(libs.plugins.cloche)
    alias(libs.plugins.mixinmcp.decompile)
}

group = providers.gradleProperty("maven_group").get()
version = providers.gradleProperty("mod_version").get()
val minecraftTarget = libs.versions.minecraft.get()
val targetSuffix = minecraftTarget.replace(".", "")
val targetJava = 21

repositories {
    cloche {
        librariesMinecraft()
        main()
        mavenFabric()
        mavenNeoforgedMeta()
        mavenNeoforged()
        mavenParchment()
    }
    mavenCentral()
    maven("https://maven.shedaniel.me/") {
        content { includeGroup("me.shedaniel") }
    }
    maven("https://api.modrinth.com/maven") {
        content { includeGroup("maven.modrinth") }
    }
    maven("https://thedarkcolour.github.io/KotlinForForge/") {
        content { includeGroup("thedarkcolour") }
    }
    maven("https://maven.fzzyhmstrs.me/") {
        content { includeGroup("me.fzzyhmstrs") }
    }
}

cloche {
    metadata {
        modId = "rootandremedy"
        name = "Root & Remedy"
        icon = "assets/rootandremedy/icon.png"
        description = "The art of the apothecary."
        license = "BML-1.1"
        author("Bare Minimum Studios")
        url = "https://github.com/BareMinimumStudios/root-and-remedy"
        sources = "https://github.com/BareMinimumStudios/root-and-remedy"
        issues = "https://github.com/BareMinimumStudios/root-and-remedy/issues"
        dependencies {
            dependency {
                modId = "minecraft"
                version { start = minecraftTarget; end = "1.21.2"; endExclusive = true }
            }
        }
    }
    common {
        mappings { official(); parchment(libs.versions.parchment) }
        mixins.from("src/main/resources/rootandremedy.mixins.json")
        sourceSet.resources.exclude("rootandremedy.mixins.json")
    }
    fabric("fabric:$minecraftTarget") {
        minecraftVersion = minecraftTarget
        loaderVersion = libs.versions.fabric.loader.get()
        includedClient()
        runs { server(); client() }
        dependencies {
            fabricApi(libs.versions.fabric.api.get())
            modImplementation(libs.fabric.language.kotlin)
            modImplementation(libs.fzzy.config.fabric)
            modImplementation(libs.diegesis.fabric)
            modCompileOnly(libs.emi.fabric)
            modCompileOnly(libs.jei.fabric)
            modCompileOnly(libs.rei.fabric)
            compileOnly(libs.mixinextras)
        }
        metadata {
            dependencies {
                dependency { modId = "java"; version(targetJava.toString()) }
                dependency { modId = "fabric-api"; version(libs.versions.fabric.api.get()) }
                dependency { modId = "fabric-language-kotlin"; version(libs.versions.fabric.language.kotlin.get()) }
                dependency { modId = "diegesis"; version(libs.versions.diegesis.get()) }
                dependency { modId = "fzzy_config"; version(libs.versions.fzzy.fabric.get()) }
            }
            entrypoint("main") {
                adapter.set("kotlin")
                value.set("com.bareminimumstudios.rootandremedy.platform.RootAndRemedyFabric")
            }
            entrypoint("emi") {
                value.set("com.bareminimumstudios.rootandremedy.compat.viewer.RemedyEmiPlugin")
            }
            entrypoint("jei_mod_plugin") {
                value.set("com.bareminimumstudios.rootandremedy.compat.viewer.RemedyJeiPlugin")
            }
            entrypoint("rei_client") {
                value.set("com.bareminimumstudios.rootandremedy.compat.viewer.RemedyReiPlugin")
            }
            entrypoint("client") {
                adapter.set("kotlin")
                value.set("com.bareminimumstudios.rootandremedy.platform.RootAndRemedyFabricClient")
            }
        }
    }
    neoforge("neoforge:$minecraftTarget") {
        minecraftVersion = minecraftTarget
        loaderVersion = libs.versions.neoforge.loader.get()
        runs { server(); client() }
        dependencies {
            modImplementation(libs.neoforge.language.kotlin)
            modImplementation(libs.fzzy.config.neoforge)
            modImplementation(libs.diegesis.neoforge)
            // NeoForge already uses official names. Keep optional viewer access transformers off Minecraft.
            compileOnly(libs.emi.neoforge)
            compileOnly(libs.jei.neoforge)
            compileOnly(libs.rei.neoforge.api) { isTransitive = false }
            compileOnly(libs.rei.neoforge.displays) { isTransitive = false }
            compileOnly(libs.mixinextras)
        }
        metadata {
            modLoader = "kotlinforforge"
            blurLogo = false
            loaderVersion { start = libs.versions.neoforge.language.kotlin.get() }
            dependencies {
                dependency { modId = "neoforge"; version(libs.versions.neoforge.loader.get()) }
                dependency { modId = "kotlinforforge"; version(libs.versions.neoforge.language.kotlin.get()) }
                dependency { modId = "diegesis"; version(libs.versions.diegesis.get()) }
                dependency { modId = "fzzy_config"; version(libs.versions.fzzy.neoforge.get()) }
            }
        }
    }
}

if (providers.gradleProperty("farmersDelight").map(String::toBoolean).getOrElse(false)) {
    apply(from = "gradle/farmers-delight.gradle.kts")
}

// Cloche resolves the common server variant for both loaders.
configurations.matching { it.name == "apiElements" || it.name == "runtimeElements" }.configureEach {
    outgoing.capability("$group:${project.name}-server:$version")
}
tasks.matching { it.name.startsWith("accessWidenFabric$targetSuffix") }.configureEach {
    dependsOn("generateFabric${targetSuffix}MappingsArtifact")
}
tasks.withType<GenerateStubApi>().configureEach {
    outputDirectory.set(layout.buildDirectory.dir("generated/$name"))
}

dependencies {
    testImplementation(kotlin("test-junit5", libs.versions.compiler.get()))
    testRuntimeOnly(libs.junit.launcher)
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }

for (loader in listOf("fabric", "neoforge")) {
    sourceSets.named("$loader$targetSuffix") {
        java.srcDir("src/$minecraftTarget/java")
    }
}

kotlin {
    jvmToolchain(targetJava)
    for (loader in listOf("fabric", "neoforge")) {
        sourceSets.named("$loader$targetSuffix") {
            kotlin.srcDirs("src/loaderShared/kotlin", "src/$minecraftTarget/kotlin", "src/$loader/$minecraftTarget/kotlin")
        }
    }
    // Match Cloche's stub compiler and the Kotlin runtimes for 1.21.1.
    @OptIn(ExperimentalBuildToolsApi::class, ExperimentalKotlinGradlePluginApi::class)
    compilerVersion.set(libs.versions.compiler.get())
    coreLibrariesVersion = libs.versions.compiler.get()
}

tasks.withType<JavaExec>().matching { it.name.startsWith("run") }.configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(targetJava)) })
    workingDir = layout.projectDirectory.dir("run/$name").asFile
    doFirst { workingDir.mkdirs() }
}
tasks.withType<Jar>().matching { it.name in setOf("fabric${targetSuffix}Jar", "neoforge${targetSuffix}Jar") }.configureEach {
    from("LICENSE") { into("META-INF/licenses"); rename { "rootandremedy-LICENSE" } }
    from("THIRD_PARTY_NOTICES.txt") { into("META-INF/licenses") }
}
