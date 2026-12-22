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

rootProject.name = "DNSGuard"

include(
    ":app",
    ":core",
    ":core-network",
    ":core-database",
    ":core-preferences",
    ":dns-engine",
    ":vpn-service",
    ":blocklist-manager",
    ":statistics",
    ":feature-dashboard",
    ":feature-providers",
    ":feature-blocklists",
    ":feature-activity",
    ":feature-settings"
)
