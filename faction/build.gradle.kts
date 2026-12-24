plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":economy"))
    implementation(project(":progression"))
    compileOnly(libs.mechanicscore)
    compileOnly(libs.weaponmechanics)

    testImplementation(testFixtures(project(":core")))
    testImplementation(testFixtures(project(":economy")))
    testImplementation(libs.mockbukkit)
}
