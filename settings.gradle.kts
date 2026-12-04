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
        // Teacher fix: CanHub Android-Image-Cropper (com.github.CanHub:...)
        // is a JitPack artifact — without this repo Gradle cannot resolve it
        // and the build fails. The Student added the dependency but not the repo.
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "FarmApp"
include(":app")
