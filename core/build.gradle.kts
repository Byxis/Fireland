plugins {
    id("fireland.java-conventions")
    `java-test-fixtures`
}

dependencies {
    implementation(libs.hikari)
    runtimeOnly(libs.mariadb)

    testFixturesImplementation(libs.testcontainers.mariadb)
}
