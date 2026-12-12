import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            pluginManager.apply("org.jetbrains.kotlin.android")

            val android = extensions.getByType(LibraryExtension::class.java)
            android.compileSdk = LastroSdk.COMPILE
            android.defaultConfig.minSdk = LastroSdk.MIN
            android.compileOptions.sourceCompatibility = JavaVersion.VERSION_17
            android.compileOptions.targetCompatibility = JavaVersion.VERSION_17
            configureKotlin()
            dependencies.add("implementation", libs.lib("kotlinx-coroutines-android"))
        }
    }
}
