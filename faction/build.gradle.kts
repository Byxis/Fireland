plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":economy"))
    implementation(project(":items"))
    implementation(project(":progression"))
    compileOnly(libs.mechanicscore)
    compileOnly(libs.weaponmechanics)
    compileOnly(libs.worldguard)

    testImplementation(testFixtures(project(":core")))
    testImplementation(testFixtures(project(":economy")))
    testImplementation(libs.mockbukkit)
}
