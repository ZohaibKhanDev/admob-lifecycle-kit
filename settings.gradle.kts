pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositories { google(); mavenCentral() }
}
rootProject.name = "AdMobLifecycleKit"

// Library modules are named after their published artifacts.
include(":admob-lifecycle-kit")
project(":admob-lifecycle-kit").projectDir = file("kit")
include(":admob-lifecycle-kit-compose")
project(":admob-lifecycle-kit-compose").projectDir = file("kit-compose")

include(":demo-shared", ":demo")
