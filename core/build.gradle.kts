plugins {
    id("fireland.java-conventions")
    `java-test-fixtures`
}

dependencies {
    implementation(libs.hikari)
    runtimeOnly(libs.mariadb)

    testImplementation(libs.mockbukkit)
    testFixturesImplementation(libs.paper)
    testFixturesImplementation(libs.mockbukkit)
    testFixturesImplementation(libs.testcontainers.mariadb)
}
