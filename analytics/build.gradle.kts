plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":core"))
    compileOnly(libs.mythicmobs)
    compileOnly(libs.phatloots)
    compileOnly(libs.mechanicscore)
    compileOnly(libs.weaponmechanics)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
    testImplementation(libs.phatloots)
}
