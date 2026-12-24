plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))

    compileOnly(libs.wgregionevents)
    compileOnly(libs.worldguard)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
}
