plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":items"))

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
}
