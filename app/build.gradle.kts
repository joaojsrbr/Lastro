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

    // Chave fixa de assinatura. No CI ela vem dos segredos LASTRO_KEYSTORE_BASE64 e
    // LASTRO_KEYSTORE_PASSWORD (o workflow grava o arquivo e exporta as variáveis abaixo).
    // Sem ela, o build usa a chave de debug, que muda a cada máquina: o APK resultante
    // não instala por cima de uma versão assinada com a chave fixa.
    val keystorePath = System.getenv("LASTRO_KEYSTORE_PATH")?.takeIf { it.isNotBlank() && file(it).exists() }
    val keystorePassword = System.getenv("LASTRO_KEYSTORE_PASSWORD").orEmpty()
    val releaseSigning = if (keystorePath != null && keystorePassword.isNotEmpty()) {
        signingConfigs.create("release") {
            storeFile = file(keystorePath)
            storePassword = keystorePassword
            keyAlias = System.getenv("LASTRO_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "lastro"
            keyPassword = keystorePassword
        }
    } else {
        logger.warn("Lastro: keystore fixa ausente, release assinado com a chave de debug.")
        signingConfigs.getByName("debug")
    }

    buildTypes {
        release {
            signingConfig = releaseSigning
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
