rootProject.name = "Fireland"

include("analytics", "common", "core", "economy", "faction", "hub", "items", "nest", "notebook", "progression",
    "server-tests", "survival", "trade", "world")

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        exclusiveContent {
            forRepository { maven("https://repo.dmulloy2.net/repository/public/") }
            filter { includeGroupAndSubgroups("net.dmulloy2") }
        }
        maven("https://repo.dmulloy2.net/repository/public/")
        maven("https://maven.enginehub.org/repo/")
        maven("https://mvn.lumine.io/repository/maven-public/")
        maven("https://repo.codemc.org/repository/maven-public/")
        maven("https://api.modrinth.com/maven") {
            content { includeGroup("maven.modrinth") }
        }
        ivy("https://fill-data.papermc.io/v1/objects/") {
            patternLayout { artifact("[classifier]/[module]-[revision].[ext]") }
            metadataSources { artifact() }
            content { includeGroup("papermc.server") }
        }
        maven("https://jitpack.io") {
            content { includeGroupByRegex("com\\.github\\..*") }
        }
    }
}
