plugins {
    id("fireland.java-conventions")
}

dependencies {
    implementation(project(":core"))

    testImplementation(libs.mockbukkit)
}
