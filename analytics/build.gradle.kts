plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":core"))
    compileOnly(libs.mythicmobs)
    compileOnly(libs.phatloots)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
    testImplementation(libs.phatloots)
}
