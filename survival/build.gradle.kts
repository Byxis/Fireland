plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    compileOnly(libs.mechanicscore)
    compileOnly(libs.weaponmechanics)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
}
