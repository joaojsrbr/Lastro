plugins {
    alias(libs.plugins.lastro.android.feature)
}

android {
    namespace = "com.lastro.feature.settings"
}

dependencies {
    implementation(libs.androidx.biometric)
}
