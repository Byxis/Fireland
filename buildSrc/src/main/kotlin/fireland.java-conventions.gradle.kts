import com.github.spotbugs.snom.Confidence
import com.github.spotbugs.snom.Effort
import com.github.spotbugs.snom.SpotBugsTask

plugins {
    java
    jacoco
    checkstyle
    pmd
    id("com.github.spotbugs")
}

private val libs = versionCatalogs.named("libs")

configurations.configureEach {
    exclude(group = "org.bukkit")
    exclude(group = "org.spigotmc")
}

dependencies {
    compileOnly(libs.findLibrary("jetbrains-annotations").get())
    compileOnly(libs.findLibrary("paper").get())

    testImplementation(platform(libs.findLibrary("junit-bom").get()))
    testImplementation(libs.findLibrary("junit-jupiter").get())
    testImplementation(libs.findLibrary("paper").get())
    testRuntimeOnly(libs.findLibrary("junit-launcher").get())
}

jacoco {
    toolVersion = libs.findVersion("jacoco").get().requiredVersion
}

checkstyle {
    toolVersion = libs.findVersion("checkstyle").get().requiredVersion
    configDirectory = rootProject.file("config")
}

pmd {
    toolVersion = libs.findVersion("pmd").get().requiredVersion
    ruleSets = emptyList()
    ruleSetFiles = files(rootProject.file("config/pmd-ruleset.xml"))
    isIgnoreFailures = true
}

spotbugs {
    toolVersion = libs.findVersion("spotbugs").get().requiredVersion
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

    withType<Test>().configureEach {
        useJUnitPlatform()

        val skipped = mutableListOf<String>()
        addTestListener(object : TestListener
        {
            override fun afterTest(descriptor: TestDescriptor, result: TestResult)
            {
                if (result.resultType == TestResult.ResultType.SKIPPED)
                {
                    skipped.add("${descriptor.className} ${descriptor.displayName}")
                }
            }
        })
        doLast {
            check(skipped.isEmpty()) { "A skipped test proves nothing:\n" + skipped.joinToString("\n") }
        }
        finalizedBy(tasks.named("jacocoTestReport"))
    }

    withType<JacocoReport>().configureEach {
        reports.csv.required = true
    }
}
