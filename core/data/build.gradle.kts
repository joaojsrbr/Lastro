plugins {
    alias(libs.plugins.lastro.android.library)
    alias(libs.plugins.lastro.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.lastro.core.data"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.database)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.documentfile)

    testImplementation(libs.junit)
}
