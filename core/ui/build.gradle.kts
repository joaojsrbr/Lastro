plugins {
    alias(libs.plugins.lastro.android.library)
    alias(libs.plugins.lastro.android.compose)
}

android {
    namespace = "com.lastro.core.ui"
}

dependencies {
    api(projects.core.designsystem)
    api(projects.core.domain)
    api(projects.core.model)
}
