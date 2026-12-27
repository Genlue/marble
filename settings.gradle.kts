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
        maven { url = uri(file("glassui-maven")) }
        google()
        mavenCentral()
    }
}

rootProject.name = "Shouji"
include(":app")
