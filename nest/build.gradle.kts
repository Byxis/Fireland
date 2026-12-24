plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":core"))
    compileOnly(libs.mythicmobs)

    testImplementation(libs.mockbukkit)
}
