import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            dependencies.add("implementation", libs.lib("androidx-room-runtime"))
            dependencies.add("implementation", libs.lib("androidx-room-ktx"))
            dependencies.add("ksp", libs.lib("androidx-room-compiler"))
        }
    }
}
