import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.android")

            val android = extensions.getByType(ApplicationExtension::class.java)
            android.compileSdk = LastroSdk.COMPILE
            android.defaultConfig.minSdk = LastroSdk.MIN
            android.defaultConfig.targetSdk = LastroSdk.TARGET
            android.compileOptions.sourceCompatibility = JavaVersion.VERSION_17
            android.compileOptions.targetCompatibility = JavaVersion.VERSION_17
            configureKotlin()
        }
    }
}
