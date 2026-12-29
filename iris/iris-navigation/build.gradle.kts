plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.irisui.navigation"
}

dependencies {
    api(project(":iris-core"))
    api(project(":iris-effects"))
    api(project(":iris-buttons"))
    // api: BackEventCompat is part of the public API (BackEventCompat.travelFromEdge), apps that build their own back
    // animation need it on their compile classpath.
    api("androidx.activity:activity-compose:1.10.1")

    testImplementation("junit:junit:4.13.2")
}
