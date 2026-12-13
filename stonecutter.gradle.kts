plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.4-fabric" /* [SC] DO NOT EDIT */

// Builds every node in one invocation.
tasks.register("chiseledBuild") {
    group = "build"
    description = "Builds every registered version/loader node."
    dependsOn(stonecutter.tasks.named("build"))
}

// Uploads every node's jar to Modrinth and CurseForge (gradle/publish.gradle.kts). Add -Ppublish.dryRun=true to build
// and log the uploads without making them, and -Ppublish.nodes=26.4-*,1.21.11-fabric to upload only those nodes.
tasks.register("publishAllMods") {
    group = "publishing"
    description = "Publishes every version/loader node to Modrinth and CurseForge."
    dependsOn(stonecutter.tasks.named("publishMods"))
    // publish.nodes picks nodes by name (`*` matches any text); a pattern that matches no node is a typo, not "none".
    val patterns = providers.gradleProperty("publish.nodes").orNull.orEmpty()
        .split(',').map(String::trim).filter(String::isNotEmpty)
    val nodes = stonecutter.versions.map { it.project }
    val unmatched = patterns.filter { pattern ->
        val regex = Regex(pattern.split('*').joinToString(".*", transform = Regex::escape))
        nodes.none(regex::matches)
    }
    if (unmatched.isNotEmpty()) {
        throw GradleException("publish.nodes: no node matches ${unmatched.joinToString()}; " +
            "nodes are ${nodes.joinToString()}")
    }
}

stonecutter parameters {
    val loader = node.metadata.project.substringAfterLast('-')

    // Loader constants, used as `//? if fabric {` / `//? if forgelike {`.
    constants["fabric"] = loader == "fabric"
    constants["neoforge"] = loader == "neoforge"
    constants["forge"] = loader == "forge"
    constants["forgelike"] = loader == "neoforge" || loader == "forge"

    // Vanilla package moves. Each pair is injective in both directions (neither spelling exists in the other era), so
    // a string swap keeps these imports out of `//?` blocks. 26.4 is the source of truth (vcsVersion).
    replacements {
        string(current.parsed < "26.4") {
            // 26.4 only accepts vanilla argument types in Commands.argument; older versions use brigadier's directly.
            replace("import net.minecraft.commands.arguments.IntegerArgument;", "import com.mojang.brigadier.arguments.IntegerArgumentType;")
            replace("IntegerArgument.integer(", "IntegerArgumentType.integer(")
            replace("IntegerArgument.getInteger(", "IntegerArgumentType.getInteger(")
        }
        string(current.parsed < "1.21.2") {
            replace("net.minecraft.world.item.equipment.trim.", "net.minecraft.world.item.armortrim.")
        }
        string(current.parsed < "1.21.11") {
            replace("import net.minecraft.world.level.gamerules.GameRules;", "import net.minecraft.world.level.GameRules;")
            // 1.21.11 renamed ResourceLocation to Identifier and moved RenderType into its own package. Dotted names
            // for imports, slashed ones for mixin descriptors.
            replace("net.minecraft.resources.Identifier", "net.minecraft.resources.ResourceLocation")
            replace("net/minecraft/resources/Identifier", "net/minecraft/resources/ResourceLocation")
            replace("Identifier.fromNamespaceAndPath(", "ResourceLocation.fromNamespaceAndPath(")
            replace("net.minecraft.client.renderer.rendertype.RenderType", "net.minecraft.client.renderer.RenderType")
            replace("net/minecraft/client/renderer/rendertype/RenderType", "net/minecraft/client/renderer/RenderType")
        }
    }
}
