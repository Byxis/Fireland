plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))

    testImplementation(testFixtures(project(":core")))
    testImplementation(testFixtures(project(":economy")))
    testImplementation(libs.mockbukkit)
}
