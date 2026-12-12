plugins {
    alias(libs.plugins.lastro.android.library)
}

android {
    namespace = "com.lastro.core.domain"
}

dependencies {
    api(projects.core.model)
    api(projects.core.data)
    implementation(libs.javax.inject)

    testImplementation(libs.junit)
}
