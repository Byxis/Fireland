import com.github.spotbugs.snom.Confidence
import com.github.spotbugs.snom.Effort
import com.github.spotbugs.snom.SpotBugsTask

plugins {
    java
    checkstyle
    pmd
    alias(libs.plugins.shadow)
    alias(libs.plugins.spotbugs)
}

group = "fr.byxis"
version = "5.0"

configurations.configureEach {
    exclude(group = "org.bukkit")
    exclude(group = "org.spigotmc")
}

dependencies {
    implementation(libs.commons.io)
    implementation(libs.hikari)
    implementation(libs.jansi)
    runtimeOnly(libs.mysql)
    runtimeOnly(libs.postgresql)

    compileOnly(libs.jetbrains.annotations)
    compileOnly(libs.paper)
    compileOnly(libs.beautyquests)
    compileOnly(libs.item.nbt.api)
    compileOnly(libs.json.simple)
    compileOnly(libs.luckperms)
    compileOnly(libs.mythicmobs)
    compileOnly(libs.phatloots)
    compileOnly(libs.protocollib)
    compileOnly(libs.vault)
    compileOnly(libs.wgregionevents)
    compileOnly(libs.worldguard)
}

checkstyle {
    toolVersion = libs.versions.checkstyle.get()
    configFile = file("config/checkstyle.xml")
}

pmd {
    toolVersion = libs.versions.pmd.get()
    ruleSets = emptyList()
    ruleSetFiles = files("config/pmd-ruleset.xml")
    isIgnoreFailures = true
}

spotbugs {
    toolVersion = libs.versions.spotbugs
    effort = Effort.MAX
    reportLevel = Confidence.HIGH
    ignoreFailures = true
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = 22
    }

    withType<SpotBugsTask>().configureEach {
        reports.create("html")
    }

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
