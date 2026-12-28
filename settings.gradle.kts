pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Martin2.0"
include(":app")

val irisModules = listOf(
    "iris-core",
    "iris-effects",
    "iris-navigation",
    "iris-buttons",
    "iris-inputs",
    "iris-content",
    "iris-popups",
    "iris-ui"
)
irisModules.forEach { moduleName ->
    include(":$moduleName")
    project(":$moduleName").projectDir = file("iris/$moduleName")
}
