import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask

plugins {
    id("fireland.java-conventions")
    alias(libs.plugins.shadow)
    alias(libs.plugins.versions)
}

group = "fr.byxis"
version = "5.0"

configurations.runtimeClasspath {
    resolutionStrategy.activateDependencyLocking()
}

dependencies {
    implementation(project(":analytics"))
    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":economy"))
    implementation(project(":faction"))
    implementation(project(":hub"))
    implementation(project(":survival"))
    implementation(project(":items"))
    implementation(project(":notebook"))
    implementation(project(":progression"))
    implementation(project(":trade"))
    implementation(project(":world"))
    implementation(libs.commons.io)
    implementation(libs.jansi)

    compileOnly(libs.item.nbt.api)
    compileOnly(libs.json.simple)
    compileOnly(libs.luckperms)
    compileOnly(libs.mythicmobs)
    compileOnly(libs.phatloots)
    compileOnly(libs.protocollib)
    compileOnly(libs.vault)
    compileOnly(libs.wgregionevents)
    compileOnly(libs.worldguard)

    testImplementation(project(":nest"))
    testImplementation(libs.mockbukkit)
}

tasks {
    processResources {
        val pluginVersion = project.version.toString()
        inputs.property("version", pluginVersion)
        filesMatching("plugin.yml") {
            expand("version" to pluginVersion)
        }
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveClassifier = ""
        mergeServiceFiles()
        filesMatching("META-INF/services/**") {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
    }

    assemble {
        dependsOn(shadowJar)
    }

    withType<DependencyUpdatesTask>().configureEach {
        val unstable = Regex("(?i).*[.-](alpha|beta|rc|m|milestone|snapshot)[.-]?\\d*.*")
        rejectVersionIf { unstable.matches(candidate.version) }
    }

    register<SftpUpload>("deploy") {
        group = "publishing"
        description = "Uploads the plugin jar to the production server."
        jar = shadowJar.flatMap { it.archiveFile }
        host = "5032.mystrator.com"
        port = 2022
        directory = "/plugins"
        username = providers.gradleProperty("firelandSftpUsername")
        password = providers.gradleProperty("firelandSftpPassword")
    }
}
