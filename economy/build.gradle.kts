plugins {
    id("fireland.java-conventions")
    `java-test-fixtures`
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    compileOnly(libs.phatloots)
    compileOnly(libs.vault)

    testFixturesImplementation(project(":common"))
    testFixturesImplementation(project(":core"))
    testFixturesImplementation(testFixtures(project(":core")))
    testFixturesImplementation(libs.mockbukkit)
    testFixturesImplementation(libs.paper)
    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
    testImplementation(libs.phatloots)
    testImplementation(libs.vault)
}
