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
    implementation(project(":trade"))
    implementation(project(":world"))
    implementation(libs.adventure.nbt) {
        isTransitive = false
    }
    compileOnly(libs.axiom)
    compileOnly(libs.mechanicscore)
    compileOnly(libs.phatloots)
    compileOnly(libs.weaponmechanics)
    compileOnly(libs.worldguard)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.mockbukkit)
    testImplementation(libs.phatloots)
    testImplementation(libs.worldguard)
}
