import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import net.msrandom.stubs.GenerateStubApi
import org.jetbrains.kotlin.buildtools.api.ExperimentalBuildToolsApi
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
plugins {
    kotlin("jvm") version libs.versions.kotlin
    alias(libs.plugins.cloche)

}
val minecraftTarget = "1.20.1"
val targetSuffix = "1201"
val javaVersion = 17
val fabricLoaderVersion = libs.versions.fabric.loader.get()
val fabricApiVersion = "0.92.12+1.20.1"
val fabricKotlinVersion = "1.13.7+kotlin.2.2.21"
val forgeVersion = "47.4.20"
val kotlinForForgeVersion = "4.13.0"
group = providers.gradleProperty("maven_group").get()
version = providers.gradleProperty("mod_version").get()
repositories {
    cloche.librariesMinecraft()
    mavenCentral()
    cloche { main(); mavenFabric(); mavenForge() }
    maven("https://thedarkcolour.github.io/KotlinForForge/") { content { includeGroup("thedarkcolour") } }
    maven("https://maven.fzzyhmstrs.me/")
    maven("https://api.modrinth.com/maven") { content { includeGroup("maven.modrinth") } }
}
cloche {
    metadata {
        modId = "rootandremedy"
        name = "Root & Remedy"
        icon = "assets/rootandremedy/icon.png"
        description = "The art of the apothecary."
        license = "BML-1.1"
        author("Bare Minimum Studios")
        contributor("pokesmells")
        url = "https://github.com/BareMinimumStudios/root-and-remedy"
        sources = "https://github.com/BareMinimumStudios/root-and-remedy"
        issues = "https://github.com/BareMinimumStudios/root-and-remedy/issues"
        dependencies {
            dependency { modId = "minecraft"; version { start = minecraftTarget; end = "1.20.2"; endExclusive = true } }
        }
    }
    common {
        mappings { official() }
        mixins.from("src/1.20.1/resources/rootandremedy.mixins.json")
        sourceSet.resources.exclude("rootandremedy.mixins.json")
    }
    fabric("fabric:$minecraftTarget") {
        sourceSet.resources.srcDir("src/fabric/resources")
        minecraftVersion = minecraftTarget
        loaderVersion = fabricLoaderVersion
        includedClient()
        runs { server(); client() }
        dependencies {
            fabricApi(fabricApiVersion.substringBefore('+'))
            modImplementation("net.fabricmc:fabric-language-kotlin:$fabricKotlinVersion")
            modImplementation("maven.modrinth:fzzy-config:JHYH0fYB")
            modImplementation("maven.modrinth:diegesis-api:GSUWDjJn")
            modCompileOnly("maven.modrinth:emi:YbXDHf8W")
            modCompileOnly("maven.modrinth:jade:ahavHbAT")
            compileOnly("net.peanuuutz.tomlkt:tomlkt-jvm:0.3.7") { isTransitive = false }
            modCompileOnly("maven.modrinth:jei:XgC44Ayp")
            compileOnly(libs.mixinextras)
        }
        metadata {
            dependencies {
                dependency { modId = "java"; version(javaVersion.toString()) }
                dependency { modId = "fabric-api"; version(fabricApiVersion) }
                dependency { modId = "fabric-language-kotlin"; version(fabricKotlinVersion) }
                dependency { modId = "fzzy_config"; version("0.7.7") }
                dependency { modId = "diegesis"; version("1.0.0-beta.35") }
            }
            entrypoint("emi") { value.set("com.bareminimumstudios.rootandremedy.compat.viewer.RemedyEmiPlugin") }
            entrypoint("jei_mod_plugin") { value.set("com.bareminimumstudios.rootandremedy.compat.viewer.RemedyJeiPlugin") }
            entrypoint("client") {
                adapter.set("kotlin")
                value.set("com.bareminimumstudios.rootandremedy.platform.RootAndRemedyFabricClient")
            }
            entrypoint("jade") { value.set("com.bareminimumstudios.rootandremedy.compat.RemedyJadePlugin") }
            entrypoint("main") {
                adapter.set("kotlin")
                value.set("com.bareminimumstudios.rootandremedy.platform.RootAndRemedyFabric")
            }
        }
    }
    forge("forge:$minecraftTarget") {
        sourceSet.resources.srcDir("src/forge/1.20.1/resources")
        minecraftVersion = minecraftTarget
        loaderVersion = forgeVersion
        runs { server(); client() }
        dependencies {
            modImplementation("thedarkcolour:kotlinforforge:$kotlinForForgeVersion")
            modImplementation("maven.modrinth:fzzy-config:53kg5uoF")
            include("io.github.llamalad7:mixinextras-forge:0.5.3")
            modRuntimeOnly("io.github.llamalad7:mixinextras-forge:0.5.3")
            modImplementation("maven.modrinth:diegesis-api:VMJX3d63")
            modCompileOnly("maven.modrinth:emi:Axuu9I9R")
            modCompileOnly("maven.modrinth:jade:Fsg63VLw")
            compileOnly("net.peanuuutz.tomlkt:tomlkt-jvm:0.3.7") { isTransitive = false }
            modCompileOnly("maven.modrinth:jei:8v3RFqan")
            compileOnly(libs.mixinextras)
        }
        metadata {
            modLoader = "kotlinforforge"
            loaderVersion { start = kotlinForForgeVersion }
            blurLogo = false
            dependencies {
                dependency { modId = "forge"; version(forgeVersion) }
                dependency { modId = "kotlinforforge"; version(kotlinForForgeVersion) }
                dependency { modId = "fzzy_config"; version("0.7.7") }
                dependency { modId = "diegesis"; version("1.0.0-beta.35") }
            }
        }
    }
}
configurations.matching { it.name == "apiElements" || it.name == "runtimeElements" }.configureEach {
    outgoing.capability("$group:${project.name}-server:$version")
}
tasks.matching { it.name.startsWith("accessWidenFabric1201") }.configureEach {
    dependsOn("generateFabric1201MappingsArtifact")
}
// Share unmodified integration code with 1.21.1. Explicitly list shared files so new
// platform code cannot accidentally enter the Java 17 build.
val legacyShared = tasks.register<Sync>("legacyShared") {
    from("src/loaderShared/kotlin", "src/1.21.1/kotlin")
    into(layout.buildDirectory.dir("generated/legacyShared"))
    val shared = listOf(
        "apothecary/RemedyDescription.kt", "client/AlembicRenderer.kt", "client/ApothecaryTips.kt",
        "client/BellowsMount.kt", "client/BookMarks.kt", "client/BrewingGuide.kt",
        "client/HandMotion.kt", "client/JarMaterial.kt", "client/KettleRenderer.kt",
        "client/RecipeBookModel.kt", "client/RemedyViews.kt", "client/TeaRendering.kt",
        "client/WorkshopHud.kt", "compat/viewer/RemedyEmiPlugin.kt", "compat/viewer/RemedyJeiPlugin.kt",
        "mixin/BrewingGuideMixin.kt", "mixin/CoatingHitMixin.kt", "mixin/CoffeeIngredientMixin.kt",
        "mixin/CoffeeMixins.kt", "mixin/KettleSmokeMixin.kt", "mixin/PreparedModelMixin.kt",
        "mixin/StationRecipientsMixin.kt", "mixin/TeaLayerMixin.kt", "RemedyCommands.kt", "RemedyConfig.kt",
        "station/BeeColony.kt", "station/BeeSettlement.kt", "station/CupBlock.kt",
        "station/FlightLane.kt", "station/Reagent.kt", "station/RemedyStations.kt",
        "station/StationClaim.kt",
    )
    include(shared.map { "com/bareminimumstudios/rootandremedy/$it" })
    filteringCharset = "UTF-8"
    filter { line: String ->
        if (line.startsWith("package ")) line + "\nimport com.bareminimumstudios.rootandremedy.legacy.*"
        else line
    }
}

kotlin {
    jvmToolchain(javaVersion)
    sourceSets.named("fabric$targetSuffix") {
        kotlin.srcDirs(legacyShared, "src/stationShared/kotlin", "src/fabric/$minecraftTarget/kotlin", "src/$minecraftTarget/kotlin")

    }
    sourceSets.named("forge$targetSuffix") {
        kotlin.srcDirs(legacyShared, "src/stationShared/kotlin", "src/forge/$minecraftTarget/kotlin", "src/$minecraftTarget/kotlin")

    }
    @OptIn(ExperimentalBuildToolsApi::class, ExperimentalKotlinGradlePluginApi::class)
    compilerVersion.set(libs.versions.kotlin.get())
    coreLibrariesVersion = libs.versions.kotlin.get()
}
tasks.withType<GenerateStubApi>().configureEach {
    outputDirectory.set(layout.buildDirectory.dir("generated/$targetSuffix/$name"))
}
dependencies {
    testImplementation(kotlin("test-junit5", "2.2.20"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}
tasks.withType<Test>().configureEach { useJUnitPlatform() }
tasks.withType<Jar>().matching { it.name == "fabric${targetSuffix}Jar" || it.name == "forge${targetSuffix}Jar" }.configureEach {
    from(rootProject.file("LICENSE")) { into("META-INF/licenses"); rename { "rootandremedy-LICENSE" } }
    from(rootProject.file("THIRD_PARTY_NOTICES.txt")) { into("META-INF/licenses") }
}


configurations.matching { it.name.startsWith("kotlinCompilerPluginClasspath") }.configureEach {
    exclude(group = "net.msrandom", module = "kmp-actual-stubs-compiler-plugin")
}


for (loader in listOf("fabric", "forge")) {
    sourceSets.named("$loader$targetSuffix") { java.srcDir("src/$minecraftTarget/java") }
}

val legacyAssets = tasks.register<Sync>("legacyAssets") {
    from("src/main/resources", "src/1.20.1/resources")
    into(layout.buildDirectory.dir("generated/legacyAssets"))
    exclude("rootandremedy.mixins.json")
    eachFile {
        path = path.replace("/recipe/", "/recipes/").replace("/advancement/", "/advancements/")
            .replace("/loot_table/", "/loot_tables/").replace("/tags/item/", "/tags/items/")
            .replace("/tags/block/", "/tags/blocks/").replace("/neoforge/", "/forge/")
            .replace("/tags/entity_type/", "/tags/entity_types/")
    }
    includeEmptyDirs = false
    doLast {
        destinationDir.resolve("pack.mcmeta").writeText("""{"pack":{"pack_format":15,"description":"Root & Remedy"}}""")
        destinationDir.resolve("assets/rootandremedy/models").walkTopDown()
            .filter { it.extension == "json" }.forEach { file ->
                val text = file.readText()
                if ("chiseled_copper" in text) file.writeText(text.replace("chiseled_copper", "cut_copper"))
            }
        val language = destinationDir.resolve("assets/rootandremedy/lang/en_us.json")
        language.writeText(language.readText().replace("a mace with", "an axe with")
            .replace("Falling mace strikes", "Falling axe strikes"))
        destinationDir.resolve("data").walkTopDown().filter { it.extension == "json" }.forEach { file ->
            val location = file.relativeTo(destinationDir).invariantSeparatorsPath
            val json = file.readText().replace("neoforge:add_features", "forge:add_features")
                .replace("minecraft:turtle_scute", "minecraft:scute")
                .replace("minecraft:breeze_rod", "minecraft:blaze_rod")
                .replace("minecraft:wind_charge", "minecraft:phantom_membrane")
            @Suppress("UNCHECKED_CAST")
            val data = JsonSlurper().parseText(json) as MutableMap<String,Any>
            if (location.startsWith("data/rootandremedy/recipes/")) {
                @Suppress("UNCHECKED_CAST")
                val result = data["result"] as MutableMap<String,Any>
                result.remove("id")?.let { result["item"] = it }
            }
            if (location.endsWith("/coatable.json")) {
                data["values"] = (data["values"] as List<*>).filterNot { it == "#minecraft:enchantable/weapon" || it == "minecraft:mace" }
            }
            if ("/advancements/" in location) {
                @Suppress("UNCHECKED_CAST")
                val icon = (data["display"] as? Map<*, *>)?.get("icon") as? MutableMap<String, Any>
                icon?.remove("id")?.let { icon["item"] = it }
                for (criterion in (data["criteria"] as Map<*, *>).values.filterIsInstance<Map<*,*>>()) {
                    val conditions = criterion["conditions"] as? Map<*,*> ?: continue
                    val items = conditions["items"] as? List<*> ?: continue
                    for (predicate in items.filterIsInstance<MutableMap<*,*>>()) {
                        val item = predicate["items"] as? String ?: continue
                        @Suppress("UNCHECKED_CAST")
                        val target = predicate as MutableMap<String, Any>
                        if (item.startsWith("#")) {
                            target.remove("items")
                            target["tag"] = item.drop(1)
                        } else target["items"] = listOf(item)
                    }
                }
            }
            file.writeText(JsonOutput.toJson(data))
        }
    }
}
sourceSets.main { resources.setSrcDirs(listOf(legacyAssets)) }
