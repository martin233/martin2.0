plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.irisui.content"
}

dependencies {
    api(project(":iris-core"))
    api(project(":iris-effects"))
}
