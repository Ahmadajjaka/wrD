plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":core"))
    implementation(project(":reports"))
    testImplementation(libs.kotlin.test.junit)
}
