plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
}

dependencies {
    implementation("com.github.mwiede:jsch:0.2.16")
    implementation(libs.spotbugs.plugin)
}
