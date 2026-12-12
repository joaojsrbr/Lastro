plugins {
    alias(libs.plugins.lastro.android.library)
    alias(libs.plugins.lastro.android.room)
    alias(libs.plugins.lastro.hilt)
}

android {
    namespace = "com.lastro.core.database"
}

dependencies {
    api(projects.core.model)
    api(libs.androidx.room.runtime)
}
