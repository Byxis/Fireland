plugins {
    id("fireland.java-conventions")
}

val paperServer = configurations.dependencyScope("paperServer")
val paperServerFiles = configurations.resolvable("paperServerFiles") {
    extendsFrom(paperServer.get())
}
val serverPlugins = configurations.dependencyScope("serverPlugins")
val serverPluginsFiles = configurations.resolvable("serverPluginsFiles") {
    extendsFrom(serverPlugins.get())
    isTransitive = false
}

dependencies {
    compileOnly(project(":core"))
    compileOnly(project(":economy"))

    testImplementation(project(":core"))
    testImplementation(project(":economy"))
    testImplementation(libs.mockbukkit)

    paperServer(libs.paper.server) {
        artifact {
            classifier = libs.versions.paper.server.sha256.get()
            type = "jar"
        }
    }
    serverPlugins(libs.server.luckperms)
    serverPlugins(libs.server.mythicmobs)
    serverPlugins(libs.phatloots)
    serverPlugins(libs.server.protocollib)
    serverPlugins(libs.server.vault)
    serverPlugins(libs.server.worldedit)
    serverPlugins(libs.server.worldguard)
    serverPlugins(libs.wgregionevents)
}

tasks {
    jar {
        archiveBaseName = "FirelandServerTests"
        archiveVersion = ""
    }

    register<Sync>("prepareServer") {
        description = "Gathers the server, the plugins and the settings used by the bots."
        into(layout.buildDirectory.dir("server-files"))
        from("server")
        from(paperServerFiles) {
            rename { "paper.jar" }
        }
        into("plugins") {
            from(serverPluginsFiles)
            from(jar)
            from(rootProject.tasks.named("shadowJar")) {
                rename { "Fireland.jar" }
            }
        }
    }
}
