import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            val app = extensions.findByType(ApplicationExtension::class.java)
            if (app != null) {
                app.buildFeatures.compose = true
            } else {
                extensions.getByType(LibraryExtension::class.java).buildFeatures.compose = true
            }

            val bom = libs.lib("androidx-compose-bom")
            dependencies.add("implementation", dependencies.platform(bom))
            dependencies.add("implementation", libs.lib("androidx-compose-ui"))
            dependencies.add("implementation", libs.lib("androidx-compose-ui-graphics"))
            dependencies.add("implementation", libs.lib("androidx-compose-foundation"))
            dependencies.add("implementation", libs.lib("androidx-compose-material3"))
            dependencies.add("implementation", libs.lib("androidx-compose-ui-tooling-preview"))
            dependencies.add("debugImplementation", libs.lib("androidx-compose-ui-tooling"))
        }
    }
}
