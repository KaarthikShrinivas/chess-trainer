pluginManagement {
    repositories {
        google()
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

rootProject.name = "ChessTrainer"

include(":app")
include(":ui-board")
include(":chess-core")
include(":engine")
include(":bots")
include(":gamestore")
include(":review")
include(":importer")
include(":playstyle")
include(":lessons")
include(":tutor")
