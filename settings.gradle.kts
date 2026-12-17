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

rootProject.name = "CrosswordDaily"

include(":app")
include(":core:puzzle")
include(":core:data")
include(":core:ui")
include(":core:sync")
include(":core:ads")
include(":core:billing")
include(":feature:puzzle")
include(":feature:home")
include(":feature:archive")
include(":feature:stats")
include(":feature:settings")
include(":tools:generator")
