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

rootProject.name = "FreeWhen"

include(":app")

include(":core:common")
include(":core:either")
include(":core:network")
include(":core:uikit")
include(":core:navigation-api")

include(":ui:mvi")
include(":ui:components")
include(":ui:design-system")

include(":data")
include(":navigation")

include(":domain:auth")
include(":domain:calendar")
include(":domain:friends")
include(":feature:auth")
include(":feature:calendar")
