plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":patients"))
    implementation(project(":core"))
    implementation(project(":security"))
    implementation(project(":database"))
    testImplementation(libs.kotlin.test.junit)
}
