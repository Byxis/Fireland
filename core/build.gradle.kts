plugins {
    id("fireland.java-conventions")
    `java-test-fixtures`
}

dependencies {
    implementation(libs.hikari)
    runtimeOnly(libs.mariadb)

    compileOnly(libs.mechanicscore)
    compileOnly(libs.weaponmechanics)

    testImplementation(libs.mockbukkit)
    testFixturesImplementation(libs.paper)
    testFixturesImplementation(libs.testcontainers.mariadb)
}
