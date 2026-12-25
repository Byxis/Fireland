plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":nest"))
    implementation(project(":world"))
    compileOnly(libs.mythicmobs)
    compileOnly(libs.server.protocollib)
    compileOnly(libs.wgregionevents)
    compileOnly(libs.worldguard)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
}
