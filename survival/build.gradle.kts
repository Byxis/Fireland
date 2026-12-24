plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":items"))
    compileOnly(libs.mechanicscore)
    compileOnly(libs.mythicmobs)
    compileOnly(libs.protocollib)
    compileOnly(libs.weaponmechanics)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
}
