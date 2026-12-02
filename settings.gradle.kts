pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories { google(); mavenCentral() }
}
rootProject.name = "MomaniSmartTransfer"

// The module is still called ":app" (so `./gradlew :app:assembleDebug` works), but its files live in
// "momani-app/". Any old "app/", "adb/" or "cli/" folder left over from the previous project is ignored.
include(":app")
project(":app").projectDir = file("momani-app")
