rootProject.name = "FramePick"

pluginManagement {
    repositories {
        // 1. 阿里云 Gradle 插件镜像（优先）
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        // 2. 阿里云 Maven Central 镜像（用于解析插件自身的依赖）
        maven("https://maven.aliyun.com/repository/central")
        // 3. 官方源作为兜底
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 1. 阿里云 Maven Central 镜像（优先）
        maven("https://maven.aliyun.com/repository/central")
        // 2. 阿里云 Google 镜像（Android 相关依赖）
        maven("https://maven.aliyun.com/repository/google")
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":androidApp")
include(":shared")
