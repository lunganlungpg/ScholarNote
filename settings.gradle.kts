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

rootProject.name = "ScholarNote"

include(":app")
include(":core:common")
include(":core:model")
include(":core:science")
include(":core:designsystem")
include(":core:database")
include(":core:datastore")
include(":core:storage")
include(":core:data")
include(":core:ui")
include(":feature:home")
include(":feature:notebooks")
include(":feature:editor")
include(":feature:pdf")
include(":feature:search")
include(":feature:tools")
include(":feature:settings")
