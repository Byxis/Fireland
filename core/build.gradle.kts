plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(libs.hikari)
    runtimeOnly(libs.mysql)

    testRuntimeOnly(libs.h2)
}
