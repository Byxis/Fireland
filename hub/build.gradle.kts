plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":analytics"))
    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":economy"))
    implementation(project(":faction"))
    implementation(project(":items"))
    implementation(project(":nest"))
    implementation(project(":progression"))
    implementation(project(":survival"))
    implementation(project(":world"))
    implementation(libs.adventure.nbt) {
        isTransitive = false
    }
    compileOnly(libs.mechanicscore)
    compileOnly(libs.weaponmechanics)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
}
