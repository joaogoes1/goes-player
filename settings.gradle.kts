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

rootProject.name = "Goes Player"
include(":app")
include(":core:common")
include(":core:database")
include(":core:designsystem")
include(":core:testing")
include(":library:api")
include(":library:impl")
include(":player:api")
include(":player:impl")
include(":playlists:api")
include(":playlists:impl")
include(":home:api")
include(":home:impl")
 