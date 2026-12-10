pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://packages.jetbrains.team/maven/p/cmp/dev") {
            content { includeGroupByRegex("org\\.jetbrains\\.compose\\.html.*") }
        }
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
        maven("https://packages.jetbrains.team/maven/p/cmp/dev") {
            content { includeGroupByRegex("org\\.jetbrains\\.compose\\.html.*") }
        }
        // spring-compose-html has no release yet: built from commit 441fda2 and pinned in the repo
        maven(rootDir.resolve("third-party/maven")) {
            content { includeModule("org.springframework.experimental", "spring-compose-html-webmvc") }
        }
    }
}

rootProject.name = "bean-brawl"

include("ui-shared", "ui-frontend", "app")
