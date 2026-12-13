plugins {
    alias(libs.plugins.lastro.android.library)
    alias(libs.plugins.lastro.android.room)
    alias(libs.plugins.lastro.hilt)
}

android {
    namespace = "com.lastro.core.database"
    testOptions.unitTests.isIncludeAndroidResources = true
}

// O schema de cada versão do banco fica versionado em core/database/schemas.
// É ele que permite escrever e testar as migrações entre versões.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    api(projects.core.model)
    api(libs.androidx.room.runtime)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
