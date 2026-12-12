plugins {
    alias(libs.plugins.lastro.android.library)
    alias(libs.plugins.lastro.android.compose)
}

android {
    namespace = "com.lastro.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.material.icons.extended)
    api(libs.androidx.compose.material3)
}
