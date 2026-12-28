plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.irisui.popups"
}

dependencies {
    api(project(":iris-core"))
    api(project(":iris-effects"))
    api(project(":iris-buttons"))
    api(project(":iris-inputs"))
    implementation("androidx.activity:activity-compose:1.10.1")
}
