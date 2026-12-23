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

rootProject.name = "AMJAD-AI"

include(
    ":app",
    ":core:common",
    ":core:design",
    ":core:database",
    ":core:network",
    ":core:permissions",
    ":core:accessibility",
    ":core:vision",
    ":core:voice",
    ":core:ai",
    ":core:media",
    ":feature:home",
    ":feature:chat",
    ":feature:floating",
    ":feature:control",
    ":feature:vision",
    ":feature:tutorials",
    ":feature:image-studio",
    ":feature:settings",
)
