plugins {
    id("fireland.java-conventions")
    `java-test-fixtures`
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    compileOnly(libs.phatloots)
    compileOnly(libs.vault)

    testFixturesImplementation(libs.paper)
    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
    testImplementation(libs.phatloots)
    testImplementation(libs.vault)
}
