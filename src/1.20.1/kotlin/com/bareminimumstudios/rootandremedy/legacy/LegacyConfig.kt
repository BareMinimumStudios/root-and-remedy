package com.bareminimumstudios.rootandremedy.legacy

import com.bareminimumstudios.rootandremedy.RemedyConfig
import me.fzzyhmstrs.fzzy_config.api.ConfigApi
import me.fzzyhmstrs.fzzy_config.api.FileType
import net.peanuuutz.tomlkt.TomlLiteral
import net.peanuuutz.tomlkt.TomlTable
import org.slf4j.Logger
import java.io.IOException

// On 1.20.1 Fzzy Config 0.7.7 leaves a non-daemon worker alive after automatic
// file creation or repair. Use its synchronous save API before registration.
@Suppress("DEPRECATION")
internal fun loadLegacyConfig(logger: Logger): RemedyConfig {
    val config = RemedyConfig()
    val format = config.fileType()
    val type = (listOf(format) + FileType.entries).firstOrNull {
        config.getDir().resolve(config.name + it.suffix()).exists()
    }
    if (type == null) {
        config.save()
    } else {
        val file = config.getDir().resolve(config.name + type.suffix())
        try {
            val decoded = type.decode(file.readText()).log()
            val input = decoded.get() as? TomlTable
            if (!decoded.isError() && input != null) {
                val defaults = ConfigApi.serializeToToml(config).get() as TomlTable
                val complete = TomlTable((defaults - "version") + input)
                val result = ConfigApi.deserializeFromToml(config, complete, "Error reading $file").log()
                // The normal file loader also calls update(). Direct TOML decoding skips that step.
                val previous = (input["version"] as? TomlLiteral)?.content?.toIntOrNull() ?: 0
                val current = (defaults["version"] as TomlLiteral).content.toInt()
                if (previous < current) config.update(previous)
                val changed = type != format || previous < current || !input.keys.containsAll(defaults.keys)
                val unknown = input.keys - defaults.keys - "medicineCooldown"
                if (!result.isError() && previous <= current && changed && unknown.isEmpty()) config.save()
            } else {
                logger.warn("Could not parse {}. Using defaults without overwriting the file.", file)
            }
        } catch (e: IOException) {
            logger.warn("Could not read {}. Using defaults.", file, e)
        }
    }
    return ConfigApi.registerConfig(config, ::RemedyConfig)
}
