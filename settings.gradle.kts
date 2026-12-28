pluginManagement {
    repositories {
        maven("https://maven.muon.rip/releases") {
            content {
                includeGroup("dev.mixinmcp")
                includeGroup("dev.mixinmcp.decompile")
            }
        }
        maven("https://maven.neoforged.net/releases")
        maven("https://libraries.minecraft.net")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.msrandom.net/repository/cloche/")
        mavenCentral()
        gradlePluginPortal()
    }
}
rootProject.name = "RootAndRemedy"
dependencyResolutionManagement {
    versionCatalogs.create("libs") { from(files("libraries.toml")) }
}

if (providers.gradleProperty("minecraftTarget").orNull == "1.20.1") {
    rootProject.buildFileName = "legacy.gradle.kts"
}
