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
val minecraftTarget = providers.gradleProperty("minecraftTarget").getOrElse(libs.versions.minecraft.get())
require(minecraftTarget in setOf("1.21.1", "26.4.1"))
val modern = minecraftTarget == "26.4.1"
val fabricApiVersion = if (modern) "0.170.1+26.4.1" else libs.versions.fabric.api.get()
val fabricKotlin = if (modern) "1.14.2+kotlin.2.4.21" else libs.versions.fabric.language.kotlin.get()
val neoVersion = if (modern) "26.4.1.5-beta" else libs.versions.neoforge.loader.get()
val forgeKotlin = if (modern) "6.6.0" else libs.versions.neoforge.language.kotlin.get()
val diegesisVersion = if (modern) "1.0.0-beta.30" else libs.versions.diegesis.get()
val targetSuffix = minecraftTarget.replace(".", "")
val targetJava = if (modern) 25 else 21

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
                version { start = minecraftTarget; end = if (modern) "26.4.2" else "1.21.2"; endExclusive = true }
            }
        }
    }
    common {
        if (!modern) mappings { official(); parchment(libs.versions.parchment) }
        mixins.from(if (modern) "src/26.4.1/rootandremedy.mixins.json" else "src/main/resources/rootandremedy.mixins.json")
        sourceSet.resources.exclude("rootandremedy.mixins.json")
    }
    fabric("fabric:$minecraftTarget") {
        minecraftVersion = minecraftTarget
        loaderVersion = libs.versions.fabric.loader.get()
        includedClient()
        runs { server(); client() }
        dependencies {
            fabricApi(if (modern) fabricApiVersion.substringBefore('+') else fabricApiVersion)
            if (modern) {
                modImplementation("net.fabricmc:fabric-language-kotlin:$fabricKotlin")
                modImplementation("maven.modrinth:fzzy-config:y3gu5Fw4")
                // Fabric Loader unpacks these Fzzy Config libraries outside development.
                // Match Minecraft's native runtime when a dependency also requests stock LWJGL.
                runtimeOnly("org.lwjgl:lwjgl:3.4.3-mojang") { version { strictly("3.4.3-mojang") } }
                runtimeOnly("blue.endless:jankson:1.2.3")
                runtimeOnly("net.peanuuutz.tomlkt:tomlkt-jvm:0.3.7")
                modImplementation("maven.modrinth:diegesis-api:sZdbKnnK")
                modCompileOnly("maven.modrinth:jei:91ezNmj9")
                modCompileOnly("maven.modrinth:jade:cyoM09gp")
            } else {
                modImplementation(libs.fabric.language.kotlin)
                modImplementation(libs.fzzy.config.fabric)
                modImplementation(libs.diegesis.fabric)
                modCompileOnly(libs.emi.fabric)
                modCompileOnly("maven.modrinth:jade:UyQM9mfd")
                modCompileOnly(libs.jei.fabric)
                modCompileOnly(libs.rei.fabric)
            }
            compileOnly(libs.mixinextras)
        }
        metadata {
            dependencies {
                dependency { modId = "java"; version(targetJava.toString()) }
                dependency { modId = "fabric-api"; version(fabricApiVersion) }
                dependency { modId = "fabric-language-kotlin"; version(fabricKotlin) }
                dependency { modId = "diegesis"; version(diegesisVersion) }
                dependency { modId = "fzzy_config"; version(if (modern) "0.7.7+26.4" else libs.versions.fzzy.fabric.get()) }
            }
            entrypoint("jade") { value.set("com.bareminimumstudios.rootandremedy.compat.RemedyJadePlugin") }
            entrypoint("main") {
                adapter.set("kotlin")
                value.set("com.bareminimumstudios.rootandremedy.platform.RootAndRemedyFabric")
            }
            if (!modern) entrypoint("emi") {
                value.set("com.bareminimumstudios.rootandremedy.compat.viewer.RemedyEmiPlugin")
            }
            entrypoint("jei_mod_plugin") {
                value.set("com.bareminimumstudios.rootandremedy.compat.viewer.RemedyJeiPlugin")
            }
            if (!modern) entrypoint("rei_client") {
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
        loaderVersion = neoVersion
        runs { server(); client() }
        dependencies {
            if (modern) {
                modImplementation("thedarkcolour:kotlinforforge-neoforge:$forgeKotlin")
                modImplementation("maven.modrinth:fzzy-config:JFuqSmSX")
                modImplementation("maven.modrinth:diegesis-api:tJeWI8J9")
                compileOnly("maven.modrinth:jei:dxwMsmOi")
                modCompileOnly("maven.modrinth:jade:TGzBmrcQ")
            } else {
                modImplementation(libs.neoforge.language.kotlin)
                modImplementation(libs.fzzy.config.neoforge)
                modImplementation(libs.diegesis.neoforge)
                // NeoForge already uses official names. Keep optional viewer access transformers off Minecraft.
                compileOnly(libs.emi.neoforge)
                modCompileOnly("maven.modrinth:jade:j3kLnyzH")
                compileOnly(libs.jei.neoforge)
                compileOnly(libs.rei.neoforge.api) { isTransitive = false }
                compileOnly(libs.rei.neoforge.displays) { isTransitive = false }
            }
            compileOnly(libs.mixinextras)
        }
        metadata {
            modLoader = "kotlinforforge"
            blurLogo = false
            loaderVersion { start = forgeKotlin }
            dependencies {
                dependency { modId = "neoforge"; version(neoVersion) }
                dependency { modId = "kotlinforforge"; version(forgeKotlin) }
                dependency { modId = "diegesis"; version(diegesisVersion) }
                dependency { modId = "fzzy_config"; version(if (modern) "0.7.7+26.4+neoforge" else libs.versions.fzzy.neoforge.get()) }
            }
        }
    }
}

if (!modern && providers.gradleProperty("farmersDelight").map(String::toBoolean).getOrElse(false)) {
    apply(from = "gradle/farmers-delight.gradle.kts")
}

// Cloche resolves the common server variant for both loaders.
configurations.matching { it.name == "apiElements" || it.name == "runtimeElements" }.configureEach {
    outgoing.capability("$group:${project.name}-server:$version")
}
tasks.matching { !modern && it.name.startsWith("accessWidenFabric$targetSuffix") }.configureEach {
    dependsOn("generateFabric${targetSuffix}MappingsArtifact")
}
tasks.withType<GenerateStubApi>().configureEach {
    outputDirectory.set(layout.buildDirectory.dir("generated/$targetSuffix/$name"))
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
            kotlin.srcDir("src/stationShared/kotlin")
            if (!modern) kotlin.srcDir("src/loaderShared/kotlin")
            kotlin.srcDirs( "src/$minecraftTarget/kotlin", "src/$loader/$minecraftTarget/kotlin")
        }
    }
    // Match Cloche's stub compiler and the Kotlin runtimes for 1.21.1.
    if (!modern) {
        @OptIn(ExperimentalBuildToolsApi::class, ExperimentalKotlinGradlePluginApi::class)
        compilerVersion.set(libs.versions.compiler.get())
        coreLibrariesVersion = libs.versions.compiler.get()
    }
}

// Cloche still writes the legacy square logo key on 26.4.1.
if (modern) {
    tasks.matching { it.name == "generateNeoforge2641ModsToml" }.configureEach {
        doLast {
            outputs.files.asFileTree.matching { include("**/neoforge.mods.toml") }.forEach { file ->
                file.writeText(file.readText().replace("logoFile =", "iconFile ="))
            }
        }
    }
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


if (modern) {
    configurations.matching { it.name.startsWith("kotlinCompilerPluginClasspath") }.configureEach {
        exclude(group = "net.msrandom", module = "kmp-actual-stubs-compiler-plugin")
    }
}

if (modern) {
    val modernResources = tasks.register<Exec>("modernResources") {
        inputs.dir("src/main/resources")
        inputs.file("scripts/modern_resources.py")
        outputs.dir(layout.buildDirectory.dir("generated/resources2641"))
        commandLine(if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3",
            "scripts/modern_resources.py")
    }
    sourceSets.main { resources.setSrcDirs(listOf(modernResources)) }
}
