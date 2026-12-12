import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Tudo que um módulo de feature precisa: Android library + Compose + Hilt +
 * navegação type-safe, e acesso às camadas core. Features nunca dependem
 * umas das outras — quem liga as rotas é o :app.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("lastro.android.library")
            pluginManager.apply("lastro.android.compose")
            pluginManager.apply("lastro.hilt")
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

            val deps = dependencies
            deps.add("implementation", deps.project(mapOf("path" to ":core:model")))
            deps.add("implementation", deps.project(mapOf("path" to ":core:data")))
            deps.add("implementation", deps.project(mapOf("path" to ":core:domain")))
            deps.add("implementation", deps.project(mapOf("path" to ":core:designsystem")))
            deps.add("implementation", deps.project(mapOf("path" to ":core:ui")))

            deps.add("implementation", libs.lib("androidx-hilt-navigation-compose"))
            deps.add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
            deps.add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            deps.add("implementation", libs.lib("androidx-navigation-compose"))
            deps.add("implementation", libs.lib("androidx-activity-compose"))
            deps.add("implementation", libs.lib("kotlinx-serialization-json"))
        }
    }
}
