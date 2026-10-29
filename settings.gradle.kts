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
        // 로컬 파서 검증용: publishToMavenLocal로 올린 took-parser를 JitPack보다 먼저 찾는다
        mavenLocal()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "took"
include(":app")
