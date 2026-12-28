plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.irisui.effects"
}

dependencies {
    api(project(":iris-core"))
}
