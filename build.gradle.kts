import net.fabricmc.loom.task.RemapJarTask
import org.apache.commons.lang3.SystemUtils

plugins {
    idea
    java
    id("gg.essential.loom")
    id("dev.architectury.architectury-pack200")
    id("com.gradleup.shadow")
}

val mod_version: String by project
val minecraft_version: String by project
val forge_version: String by project
val mcp_mappings: String by project
val java_version: String by project
val mixin_version: String by project
val mixin_processor_version: String by project
val junit_version: String by project
val oneconfig_version: String by project
val oneconfig_wrapper_version: String by project

// With -PoneConfigRuntime=true, the development client runs with OneConfig installed.
val oneConfigRuntime = providers.gradleProperty("oneConfigRuntime").map { it.toBoolean() }.getOrElse(false)
val oneConfigTweaker = "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker"
val mixinTweaker = "org.spongepowered.asm.launch.MixinTweaker"

val modId = rootProject.name
val mixinConfig = "mixins.$modId.json"

version = "$mod_version+$minecraft_version"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(java_version))
}

// Forge discovers a development mod's assets next to its classes.
sourceSets.main {
    output.setResourcesDir(sourceSets.main.flatMap { it.java.classesDirectory })
}

// Libraries bundled into the mod's jar: only Mixin, which Forge 1.8.9 does not ship.
val bundled: Configuration by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}

loom {
    runConfigs {
        "client" {
            if (SystemUtils.IS_OS_MAC_OSX) {
                // This argument causes a crash on macOS.
                vmArgs.remove("-XstartOnFirstThread")
            }
            programArgs("--tweakClass", mixinTweaker)
            if (oneConfigRuntime) {
                programArgs("--tweakClass", oneConfigTweaker)
            }
        }
        remove(getByName("server"))
    }
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
        mixinConfig(mixinConfig)
    }
    mixin {
        useLegacyMixinAp.set(true)
        add(sourceSets.main.get(), "mixins.$modId.refmap.json")
    }
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/") {
        content {
            includeGroup("org.spongepowered")
        }
    }
    maven("https://repo.polyfrost.org/releases") {
        content {
            includeGroup("cc.polyfrost")
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    mappings("de.oceanlabs.mcp:mcp_stable:$mcp_mappings")
    forge("net.minecraftforge:forge:$forge_version")

    bundled("org.spongepowered:mixin:$mixin_version") {
        isTransitive = false
    }
    annotationProcessor("org.spongepowered:mixin:$mixin_processor_version:processor")

    // OneConfig is optional: compile against its config API only. Players install it themselves.
    modCompileOnly("cc.polyfrost:oneconfig-1.8.9-forge:$oneconfig_version") {
        isTransitive = false
    }
    if (oneConfigRuntime) {
        // Polyfrost's launch wrapper downloads and loads OneConfig when the game starts.
        runtimeOnly("cc.polyfrost:oneconfig-wrapper-launchwrapper:$oneconfig_wrapper_version")
    }

    testImplementation(platform("org.junit:junit-bom:$junit_version"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    val properties = mapOf(
        "version" to project.version,
        "minecraft_version" to minecraft_version,
        "java_version" to java_version,
    )
    inputs.properties(properties)
    filesMatching(listOf("mcmod.info", "version.properties", mixinConfig)) {
        expand(properties)
    }
}

tasks.withType<Jar>().configureEach {
    manifest.attributes(
        // Mixin's tweaker loads the mod's mixins; the mod still loads as a normal Forge mod.
        "TweakClass" to mixinTweaker,
        "MixinConfigs" to mixinConfig,
        "FMLCorePluginContainsFMLMod" to "true",
        "ForceLoadAsMod" to "true",
    )
}

// Only the remapped jar belongs in build/libs: the mod's classes plus Mixin, remapped to the game's runtime names.
tasks.jar {
    archiveClassifier.set("dev")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
}

tasks.shadowJar {
    archiveClassifier.set("dev-bundled")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
    configurations = listOf(bundled)
    // Mixin's jar also holds its annotation processor, which only the build uses.
    exclude("org/spongepowered/tools/obfuscation/**")
    exclude("META-INF/services/javax.annotation.processing.Processor")
    exclude("META-INF/services/org.spongepowered.tools.obfuscation.service.IObfuscationService")
    // Mixin's license, which comes with its classes; the name keeps it apart from the mod's own license.
    filesMatching("LICENSE.txt") {
        path = "META-INF/LICENSE_mixin.txt"
    }
}

tasks.named<RemapJarTask>("remapJar") {
    inputFile.set(tasks.shadowJar.flatMap { it.archiveFile })
    archiveClassifier.set("")
}
