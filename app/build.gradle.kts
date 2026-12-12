plugins {
    alias(libs.plugins.lastro.android.application)
    alias(libs.plugins.lastro.android.compose)
    alias(libs.plugins.lastro.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.lastro.app"

    defaultConfig {
        applicationId = "com.lastro.app"
        // O workflow de release passa estes valores a partir da tag (ex.: v1.2.0).
        versionCode = (findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (findProperty("versionName") as String?) ?: "1.0.0"
    }

    buildTypes {
        release {
            // Assinado com a chave de debug para instalar direto do CI.
            // Troque por uma keystore própria antes de publicar na Play Store.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.ui)

    implementation(projects.feature.home)
    implementation(projects.feature.transactions)
    implementation(projects.feature.planning)
    implementation(projects.feature.portfolio)
    implementation(projects.feature.reports)
    implementation(projects.feature.settings)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.serialization.json)
}
