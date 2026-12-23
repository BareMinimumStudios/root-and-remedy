import groovy.json.JsonSlurper
import net.fabricmc.classtweaker.api.ClassTweaker
import net.fabricmc.classtweaker.api.ClassTweakerReader
import net.fabricmc.classtweaker.api.ClassTweakerWriter
import net.fabricmc.classtweaker.visitors.ClassTweakerRemapperVisitor
import net.fabricmc.tinyremapper.NonClassCopyMode
import net.fabricmc.tinyremapper.OutputConsumerPath
import net.fabricmc.tinyremapper.TinyRemapper
import net.fabricmc.tinyremapper.TinyUtils
import net.fabricmc.tinyremapper.extension.mixin.MixinExtension
import java.nio.file.FileSystems
import java.nio.file.Files

buildscript {
    repositories {
        maven("https://maven.fabricmc.net/") { content { includeGroup("net.fabricmc") } }
        mavenCentral()
    }
    dependencies {
        val libs = project.extensions.getByType<VersionCatalogsExtension>().named("libs")
        classpath(libs.findLibrary("fabric-tweaker").get())
        classpath(libs.findLibrary("tiny-remapper").get())
    }
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
val suffix = catalog.findVersion("minecraft").get().requiredVersion.replace(".", "")
val farmersDelight = configurations.detachedConfiguration(
    dependencies.create(catalog.findLibrary("farmers-delight-fabric").get().get())
).apply { isTransitive = false }

// Cloche's Fabric writer selects v1 unconditionally. Use the original format so
// the recipe book extensions and the classes that use them share one mapping.
@CacheableTask
abstract class RemapFarmersDelight : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val mod: RegularFileProperty

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val mappings: RegularFileProperty

    @get:Classpath
    abstract val minecraft: ConfigurableFileCollection

    @get:OutputFile
    abstract val namedJar: RegularFileProperty

    @TaskAction
    fun remap() {
        val input = mod.get().asFile.toPath()
        val output = namedJar.get().asFile.toPath()
        Files.deleteIfExists(output)
        val remapper = TinyRemapper.newRemapper()
            .withMappings(TinyUtils.createTinyMappingProvider(mappings.get().asFile.toPath(), "intermediary", "named"))
            .extension(MixinExtension())
            .ignoreFieldDesc(true)
            .renameInvalidLocals(true)
            .rebuildSourceFilenames(true)
            .build()
        try {
            OutputConsumerPath.Builder(output).build().use { consumer ->
                consumer.addNonClassFiles(input, NonClassCopyMode.FIX_META_INF, remapper)
                remapper.readClassPath(*minecraft.files.map(File::toPath).toTypedArray())
                remapper.readInputs(input)
                remapper.apply(consumer)
            }
            FileSystems.newFileSystem(output).use { jar ->
                val metadata = JsonSlurper().parseText(Files.readString(jar.getPath("fabric.mod.json"))) as Map<*, *>
                val path = jar.getPath(metadata["accessWidener"] as String)
                val rules = Files.readAllBytes(path)
                val writer = ClassTweakerWriter.create(ClassTweakerReader.readVersion(rules))
                val visitor = ClassTweakerRemapperVisitor(writer, remapper.environment.remapper, "intermediary", "named")
                ClassTweakerReader.create(visitor).read(rules, "intermediary")
                val mapped = writer.output
                val extensions = ClassTweaker.newInstance()
                ClassTweakerReader.create(extensions).read(mapped, "named")
                check(extensions.getEnumExtensions("net/minecraft/world/inventory/RecipeBookType").size == 1 &&
                    extensions.getEnumExtensions("net/minecraft/client/RecipeBookCategories").size == 4) {
                    "Farmer's Delight lost its cooking recipe book or client categories during remapping"
                }
                Files.write(path, mapped)
            }
        } finally {
            remapper.finish()
        }
    }
}

val remapFarmersDelight = tasks.register<RemapFarmersDelight>("remapFarmersDelight") {
    mod.set(layout.file(farmersDelight.elements.map { it.single().asFile }))
    mappings.set(layout.file(tasks.named("loadFabric${suffix}Mappings").map { it.outputs.files.singleFile }))
    minecraft.from(
        tasks.named("remapFabric${suffix}CommonMinecraftIntermediary"),
        tasks.named("remapFabric${suffix}ClientMinecraftIntermediary")
    )
    namedJar.set(layout.buildDirectory.file("dev-mods/farmersdelight-named.jar"))
}

tasks.named("check") { dependsOn(remapFarmersDelight) }
tasks.withType<JavaExec>().matching { it.name.startsWith("runFabric$suffix") }.configureEach {
    classpath(remapFarmersDelight)
}
