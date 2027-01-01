plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":core"))
    compileOnly(libs.mechanicscore)
    compileOnly(libs.phatloots)
    compileOnly(libs.weaponmechanics)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
    testImplementation(libs.phatloots)
}
