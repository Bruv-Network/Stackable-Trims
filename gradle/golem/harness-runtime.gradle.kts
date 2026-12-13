// Puts Golem Core's -dev jar (the regular jar plus the harness listener, idle unless the harness launched the client)
// on this node's dev run only, from the GitHub release named by deps.golemcore. The mod's own jars never contain or
// require it. Apply last in a loader buildscript.

val golemCore = (findProperty("deps.golemcore") as String?)?.trim().orEmpty()

if (golemCore.isNotEmpty()) {
    repositories {
        exclusiveContent {
            forRepository {
                ivy("https://github.com/Warfactory-Official/Golem-Core/releases/download") {
                    name = "Golem-Core"
                    patternLayout { artifact("v[revision]/[module]-[revision]+[classifier].[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeGroup("github.golem-core") }
        }
    }

    // Loom remaps mod jars below 26 and Forge's toolkit always does; NeoForge and 26.x Fabric take the jar as is.
    val cfg = listOf("modLocalRuntime", "modRuntimeOnly", "localRuntime", "runtimeOnly").first { it in configurations.names }
    val loader = project.name.substringAfterLast('-')
    dependencies.add(cfg, "github.golem-core:golemcore-$loader:$golemCore:${property("deps.minecraft")}-dev")
    (findProperty("deps.fabric_api") as String?)?.let { dependencies.add(cfg, "net.fabricmc.fabric-api:fabric-api:$it") }

    apply(from = rootProject.file("gradle/golem/harness-spec.gradle.kts"))
}
