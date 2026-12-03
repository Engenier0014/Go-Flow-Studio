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

rootProject.name = "GoFlowStudio"

include(":app")
include(":core:model")
include(":core:data")
include(":core:designsystem")
include(":feature:home")
include(":feature:project")
include(":feature:studio")
include(":feature:browser")
include(":feature:library")
include(":feature:settings")
